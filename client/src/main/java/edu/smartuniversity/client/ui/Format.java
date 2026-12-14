package edu.smartuniversity.client.ui;

import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Role;

/** Small text helpers so table cells and detail rows never show "null". */
public final class Format {

    private Format() {
    }

    public static String text(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    public static String text(Object value) {
        return value == null ? "-" : String.valueOf(value);
    }

    public static String seats(int availableSeats) {
        return availableSeats <= 0 ? "Full" : availableSeats + " left";
    }

    public static String role(Role role) {
        if (role == null) {
            return "-";
        }
        return switch (role) {
            case STUDENT -> "Student";
            case INSTRUCTOR -> "Instructor";
            case ADMIN -> "Administrator";
        };
    }

    public static String status(EnrollmentStatus status) {
        if (status == null) {
            return "-";
        }
        return switch (status) {
            case ENROLLED -> "Enrolled";
            case DROPPED -> "Dropped";
            case COMPLETED -> "Completed";
        };
    }
}
