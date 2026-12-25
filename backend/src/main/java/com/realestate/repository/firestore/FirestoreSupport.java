package com.realestate.repository.firestore;

import com.google.api.core.ApiFuture;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.Transaction;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;

/**
 * Shared Firestore marshalling, query execution, pagination, and hashing helpers.
 */
public final class FirestoreSupport {

    private FirestoreSupport() {
    }

    public static <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for Firestore operation", ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException("Firestore operation failed", cause);
        }
    }

    public static <T> T runTransaction(Firestore firestore, Function<Transaction, T> fn) {
        return await(firestore.runTransaction(fn::apply));
    }

    public static List<QueryDocumentSnapshot> fetchAll(Query query) {
        return await(query.get()).getDocuments();
    }

    public static Timestamp toTimestamp(Instant instant) {
        return instant == null ? null : Timestamp.ofTimeSecondsAndNanos(instant.getEpochSecond(), instant.getNano());
    }

    public static Instant getInstant(DocumentSnapshot doc, String field) {
        Timestamp ts = doc.getTimestamp(field);
        if (ts != null) {
            return Instant.ofEpochSecond(ts.getSeconds(), ts.getNanos());
        }
        String raw = doc.getString(field);
        return raw == null || raw.isBlank() ? null : Instant.parse(raw);
    }

    public static UUID getUuid(DocumentSnapshot doc, String field) {
        String raw = doc.getString(field);
        return raw == null || raw.isBlank() ? null : UUID.fromString(raw);
    }

    public static String uuidToString(UUID id) {
        return id == null ? null : id.toString();
    }

    public static BigDecimal getBigDecimal(DocumentSnapshot doc, String field) {
        Object val = doc.get(field);
        if (val == null) {
            return null;
        }
        if (val instanceof BigDecimal bd) {
            return bd;
        }
        if (val instanceof Number num) {
            return BigDecimal.valueOf(num.doubleValue());
        }
        String str = val.toString().trim();
        return str.isEmpty() ? null : new BigDecimal(str);
    }

    public static String decimalToString(BigDecimal val) {
        return val == null ? null : val.toPlainString();
    }

    public static Double decimalToDouble(BigDecimal val) {
        return val == null ? null : val.doubleValue();
    }

    public static Integer getInteger(DocumentSnapshot doc, String field) {
        Long val = doc.getLong(field);
        return val == null ? null : val.intValue();
    }

    public static int getInt(DocumentSnapshot doc, String field, int defaultVal) {
        Long val = doc.getLong(field);
        return val == null ? defaultVal : val.intValue();
    }

    public static long getLong(DocumentSnapshot doc, String field, long defaultVal) {
        Long val = doc.getLong(field);
        return val == null ? defaultVal : val;
    }

    public static boolean getBoolean(DocumentSnapshot doc, String field, boolean defaultVal) {
        Boolean val = doc.getBoolean(field);
        return val == null ? defaultVal : val;
    }

    public static <T> List<T> paginate(List<T> items, int page, int size) {
        if (items.isEmpty() || size <= 0 || page < 0) {
            return Collections.emptyList();
        }
        int from = page * size;
        if (from >= items.size()) {
            return Collections.emptyList();
        }
        int to = Math.min(from + size, items.size());
        return new ArrayList<>(items.subList(from, to));
    }

    public static boolean containsIgnoreCase(String haystack, String needle) {
        if (needle == null || needle.isBlank()) {
            return true;
        }
        if (haystack == null) {
            return false;
        }
        return haystack.toLowerCase(Locale.ROOT).contains(needle.trim().toLowerCase(Locale.ROOT));
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
