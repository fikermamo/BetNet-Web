package com.realestate.service.auth;

import com.realestate.exception.AppException;

import java.util.Locale;
import java.util.regex.Pattern;

public final class CredentialValidator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern ETHIOPIAN_PHONE_PATTERN = Pattern.compile("^(0[79]\\d{8}|\\+251[79]\\d{8})$");
    private static final Pattern FULL_NAME_PATTERN = Pattern.compile("^[A-Za-z\\u1200-\\u137F\\u1380-\\u139F\\u2D80-\\u2DDF\\uAB00-\\uAB2F\\s'-]{2,100}$");
    private static final Pattern LOCATION_PATTERN = Pattern.compile("^[A-Za-z\\u1200-\\u137F\\u1380-\\u139F\\u2D80-\\u2DDF\\uAB00-\\uAB2F\\s'./-]{2,100}$");
    private static final Pattern HAS_LETTER_PATTERN = Pattern.compile(".*[A-Za-z\\u1200-\\u137F\\u1380-\\u139F\\u2D80-\\u2DDF\\uAB00-\\uAB2F].*");
    private static final Pattern HAS_UPPER = Pattern.compile(".*[A-Z].*");
    private static final Pattern HAS_LOWER = Pattern.compile(".*[a-z].*");
    private static final Pattern HAS_SPECIAL = Pattern.compile(".*[^A-Za-z0-9\\s].*");

    private CredentialValidator() {
    }

    public static String validateFullName(String fullName, String fieldName) {
        if (fullName == null || fullName.isBlank()) {
            throw AppException.badRequest("Full name must contain letters and valid name separators only.", fieldName);
        }
        String trimmed = fullName.trim().replaceAll("\\s+", " ");
        if (!FULL_NAME_PATTERN.matcher(trimmed).matches() || !HAS_LETTER_PATTERN.matcher(trimmed).matches()) {
            throw AppException.badRequest("Full name must contain letters and valid name separators only.", fieldName);
        }
        return trimmed;
    }

    public static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        String trimmed = email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw AppException.badRequest("Please enter a valid email address.", "email");
        }
        return trimmed;
    }

    public static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String trimmed = phone.trim();
        if (!ETHIOPIAN_PHONE_PATTERN.matcher(trimmed).matches()) {
            throw AppException.badRequest("Enter a valid Ethiopian mobile number: 09XXXXXXXX, 07XXXXXXXX, +2519XXXXXXXX, or +2517XXXXXXXX.", "phone");
        }
        return trimmed;
    }

    public static void requireAtLeastOneIdentifier(String email, String phone) {
        if (email == null && phone == null) {
            throw AppException.badRequest("Please enter a valid email address.", "email");
        }
    }

    public static void requireStrongPassword(String password, String fieldName) {
        if (password == null || password.isBlank() || password.length() < 8 || password.length() > 128) {
            throw AppException.badRequest(
                    "Password must contain at least 8 characters, one uppercase letter, one lowercase letter, and one special character.",
                    fieldName);
        }
        if (!HAS_UPPER.matcher(password).matches()
                || !HAS_LOWER.matcher(password).matches()
                || !HAS_SPECIAL.matcher(password).matches()) {
            throw AppException.badRequest(
                    "Password must contain at least 8 characters, one uppercase letter, one lowercase letter, and one special character.",
                    fieldName);
        }
    }

    public static String validateLocation(String location, String fieldName, boolean required) {
        if (location == null || location.isBlank()) {
            if (required) {
                throw AppException.badRequest("Enter a valid location using letters and spaces.", fieldName);
            }
            return null;
        }
        String trimmed = location.trim().replaceAll("\\s+", " ");
        if (!LOCATION_PATTERN.matcher(trimmed).matches() || !HAS_LETTER_PATTERN.matcher(trimmed).matches()) {
            throw AppException.badRequest("Enter a valid location using letters and spaces.", fieldName);
        }
        return trimmed;
    }

    public static String validatePropertyTitle(String title) {
        if (title == null || title.isBlank()) {
            throw AppException.badRequest("Property title must contain descriptive letters and cannot be numeric-only.", "title");
        }
        String trimmed = title.trim().replaceAll("\\s+", " ");
        if (trimmed.length() < 3 || trimmed.length() > 140
                || !HAS_LETTER_PATTERN.matcher(trimmed).matches()
                || trimmed.matches("^[\\d\\s-]+$")) {
            throw AppException.badRequest("Property title must contain descriptive letters and cannot be numeric-only.", "title");
        }
        return trimmed;
    }

    public static String validatePropertyDescription(String description) {
        if (description == null || description.isBlank()) {
            throw AppException.badRequest("Property description must be between 10 and 4000 characters.", "description");
        }
        String trimmed = description.trim();
        if (trimmed.length() < 10 || trimmed.length() > 4000) {
            throw AppException.badRequest("Property description must be between 10 and 4000 characters.", "description");
        }
        return trimmed;
    }
}
