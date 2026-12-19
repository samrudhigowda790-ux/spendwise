package validation;

import transaction.TransactionType;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Centralized, reusable input validation utility for SpendWise (Module D).
 */
public final class InputValidator {

    private InputValidator() {
    }

    public static double validatePositiveAmount(double amount, String fieldName) {
        if (!Double.isFinite(amount)) {
            throw new ValidationException(fieldName + " must be a valid finite number.");
        }
        double rounded = Math.round(amount * 100.0) / 100.0;
        if (rounded <= 0.0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
        return rounded;
    }

    public static double parsePositiveAmount(String raw, String fieldName) {
        String text = validateRequiredText(raw, fieldName);
        try {
            double value = Double.parseDouble(text);
            return validatePositiveAmount(value, fieldName);
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a valid numeric value.");
        }
    }

    public static int validatePositiveId(int id, String fieldName) {
        if (id <= 0) {
            throw new ValidationException(fieldName + " must be a positive integer.");
        }
        return id;
    }

    public static int parsePositiveId(String raw, String fieldName) {
        String text = validateRequiredText(raw, fieldName);
        try {
            int value = Integer.parseInt(text);
            return validatePositiveId(value, fieldName);
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a valid whole number.");
        }
    }

    public static String validateRequiredText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }

    public static String normalizeOptionalText(String value) {
        return (value == null) ? "" : value.trim();
    }

    public static LocalDate parseDate(String raw, boolean defaultToToday) {
        String trimmed = (raw == null) ? "" : raw.trim();
        if (trimmed.isEmpty()) {
            if (defaultToToday) {
                return LocalDate.now();
            }
            throw new ValidationException("Date cannot be empty. Use YYYY-MM-DD format.");
        }
        try {
            return LocalDate.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw new ValidationException(
                    "Invalid date '" + trimmed + "'. Please use YYYY-MM-DD format (e.g., 2026-12-19).", e);
        }
    }

    public static LocalDate validateDateNotNull(LocalDate date) {
        if (date == null) {
            throw new ValidationException("Date cannot be null.");
        }
        return date;
    }

    public static YearMonth parseMonth(String raw) {
        String trimmed = validateRequiredText(raw, "Month");
        try {
            return YearMonth.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw new ValidationException(
                    "Invalid month '" + trimmed + "'. Please use YYYY-MM format (e.g., 2026-12).", e);
        }
    }

    public static String validateMonthString(String raw) {
        return parseMonth(raw).toString();
    }

    public static TransactionType parseTransactionType(String raw) {
        String trimmed = validateRequiredText(raw, "Transaction type").toUpperCase(Locale.ROOT);
        try {
            return TransactionType.valueOf(trimmed);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(
                    "Invalid transaction type '" + raw + "'. Allowed values: INCOME, EXPENSE.", e);
        }
    }

    public static void validateCategoryExists(String categoryName, boolean exists) {
        validateRequiredText(categoryName, "Category");
        if (!exists) {
            throw new ValidationException(
                    "Category '" + categoryName.trim() + "' does not exist. Please create the category first.");
        }
    }
}
