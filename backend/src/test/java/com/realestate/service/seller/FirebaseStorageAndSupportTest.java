package com.realestate.service.seller;

import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.Bucket;
import com.realestate.exception.AppException;
import com.realestate.repository.firestore.FirestoreSupport;
import com.realestate.service.seller.FileStorageService.StoredFile;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FirebaseStorageAndSupportTest {

    @Test
    void firebaseStorageStoresValidatedPdfAndLoadsPrivateResource() throws Exception {
        Bucket bucket = mock(Bucket.class);
        Blob blob = mock(Blob.class);
        FirebaseStorageService storage = new FirebaseStorageService(bucket);

        byte[] pdfBytes = "%PDF-1.7\n1 0 obj\n".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "deed?.pdf", "application/pdf", pdfBytes);
        UUID propertyId = UUID.randomUUID();

        StoredFile stored = storage.storePropertyDocument(propertyId, file);

        assertThat(stored.privateFileKey()).startsWith("property-docs/" + propertyId + "/").endsWith(".pdf");
        assertThat(stored.sanitizedFilename()).isEqualTo("deed_.pdf");
        assertThat(stored.detectedContentType()).isEqualTo("application/pdf");
        verify(bucket).create(eq(stored.privateFileKey()), any(InputStream.class), eq("application/pdf"));

        when(bucket.get(stored.privateFileKey())).thenReturn(blob);
        when(blob.exists()).thenReturn(true);
        when(blob.getContent()).thenReturn(pdfBytes);

        Resource loaded = storage.loadAsResource(stored.privateFileKey());
        assertThat(loaded.getContentAsByteArray()).isEqualTo(pdfBytes);
    }

    @Test
    void firebaseStorageRejectsSpoofedMagicHeaderAndPathTraversal() {
        Bucket bucket = mock(Bucket.class);
        FirebaseStorageService storage = new FirebaseStorageService(bucket);

        MockMultipartFile spoofed = new MockMultipartFile("file", "fake.png", "image/png", "NOT_A_PNG".getBytes());
        assertThatThrownBy(() -> storage.storePropertyImage(UUID.randomUUID(), spoofed))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("does not match its declared")
                .satisfies(ex -> assertThat(((AppException) ex).getStatus().value()).isEqualTo(400));

        assertThatThrownBy(() -> storage.loadAsResource("../secret.txt"))
                .isInstanceOf(AppException.class);
    }

    @Test
    void firestoreSupportMarshalsTimestampsDecimalsAndPagination() {
        Instant now = Instant.parse("2026-12-24T22:15:00Z");
        Timestamp ts = FirestoreSupport.toTimestamp(now);
        DocumentSnapshot doc = mock(DocumentSnapshot.class);
        when(doc.getTimestamp("createdAt")).thenReturn(ts);
        when(doc.get("price")).thenReturn("15000.50");

        assertThat(FirestoreSupport.getInstant(doc, "createdAt")).isEqualTo(now);
        assertThat(FirestoreSupport.getBigDecimal(doc, "price")).isEqualByComparingTo(new BigDecimal("15000.50"));
        assertThat(FirestoreSupport.paginate(List.of(1, 2, 3, 4, 5), 1, 2)).containsExactly(3, 4);
        assertThat(FirestoreSupport.sha256Hex("test@betnet.et")).hasSize(64);
    }
}
