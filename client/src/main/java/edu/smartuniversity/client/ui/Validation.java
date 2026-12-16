package edu.smartuniversity.client.ui;

import java.util.regex.Pattern;

/**
 * Input rules shared by every screen. Each method returns {@code null} when the value is
 * acceptable, or a sentence the screen can show next to the field.
 *
 * <p>No JavaFX types are used here on purpose, so the rules are unit-testable without a display.</p>
 */
public final class Validation {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]{3,32}$");
    private static final Pattern LETTER_GRADE = Pattern.compile("^[A-Fa-f][+-]?$");

    private Validation() {
    }

    public static String required(String value, String fieldName) {
        return value == null || value.isBlank() ? fieldName + " is required." : null;
    }

    public static String username(String value) {
        String required = required(value, "Username");
        if (required != null) {
            return required;
        }
        if (!USERNAME.matcher(value.trim()).matches()) {
            return "Username must be 3-32 characters: letters, digits, dot, dash or underscore.";
        }
        return null;
    }

    public static String password(String value) {
        String required = required(value, "Password");
        if (required != null) {
            return required;
        }
        if (value.length() < 6) {
            return "Password must be at least 6 characters.";
        }
        return null;
    }

    public static String email(String value) {
        String required = required(value, "Email");
        if (required != null) {
            return required;
        }
        if (!EMAIL.matcher(value.trim()).matches()) {
            return "Enter a valid email address, for example name@university.edu.";
        }
        return null;
    }

    /** A whole number greater than zero, used for capacity. */
    public static String positiveInt(String value, String fieldName) {
        String required = required(value, fieldName);
        if (required != null) {
            return required;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed <= 0) {
                return fieldName + " must be greater than zero.";
            }
            return null;
        } catch (NumberFormatException e) {
            return fieldName + " must be a whole number.";
        }
    }

    /** A whole number from 1 to 6, used for the academic year. */
    public static String academicYear(String value) {
        String required = required(value, "Academic year");
        if (required != null) {
            return required;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed < 1 || parsed > 6) {
                return "Academic year must be between 1 and 6.";
            }
            return null;
        } catch (NumberFormatException e) {
            return "Academic year must be a whole number between 1 and 6.";
        }
    }

    /**
     * A grade is either a letter (A-F, optionally with + or -) or a number from 0 to 100.
     */
    public static String grade(String value) {
        String required = required(value, "Grade");
        if (required != null) {
            return required;
        }
        String trimmed = value.trim();
        if (LETTER_GRADE.matcher(trimmed).matches()) {
            return null;
        }
        try {
            double parsed = Double.parseDouble(trimmed);
            if (parsed < 0 || parsed > 100) {
                return "A numeric grade must be between 0 and 100.";
            }
            return null;
        } catch (NumberFormatException e) {
            return "Use a letter grade (A-F, A+ ...) or a number from 0 to 100.";
        }
    }

    /** Course capacity is a non-negative whole number; the protocol allows 0. */
    public static String nonNegativeInt(String value, String fieldName) {
        String required = required(value, fieldName);
        if (required != null) {
            return required;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed < 0 ? fieldName + " cannot be negative." : null;
        } catch (NumberFormatException e) {
            return fieldName + " must be a whole number.";
        }
    }
}
