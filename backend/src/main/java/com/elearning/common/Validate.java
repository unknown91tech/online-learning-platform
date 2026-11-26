package com.elearning.common;

import com.elearning.exception.ValidationException;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Small, reusable validation helpers used by the model classes and services.
 * Every method throws a {@link ValidationException} with a readable message,
 * which the GlobalExceptionHandler turns into an HTTP 400 response.
 */
public final class Validate {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Validate() {
    }

    public static String text(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " must not be empty");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(field + " must be at most " + maxLength + " characters");
        }
        return trimmed;
    }

    public static String optionalText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return text(value, field, maxLength);
    }

    public static String email(String value) {
        String email = text(value, "Email", 255).toLowerCase();
        if (!EMAIL.matcher(email).matches()) {
            throw new ValidationException("Invalid email address: " + value);
        }
        return email;
    }

    public static int range(int value, int min, int max, String field) {
        if (value < min || value > max) {
            throw new ValidationException(field + " must be between " + min + " and " + max);
        }
        return value;
    }

    public static <T> T notNull(T value, String field) {
        if (value == null) {
            throw new ValidationException(field + " is required");
        }
        return value;
    }

    /** Time-range validation: the end date may not be before the start date. */
    public static void dateRange(LocalDate start, LocalDate end) {
        notNull(start, "Start date");
        notNull(end, "End date");
        if (end.isBefore(start)) {
            throw new ValidationException("End date (" + end + ") must not be before start date (" + start + ")");
        }
    }

    public static boolean isValidEmail(String value) {
        return value != null && EMAIL.matcher(value.trim()).matches();
    }
}
