package edu.smartuniversity.shared.models;

/**
 * Student-specific profile information attached to a {@link User} account.
 */
public record Student(
        int studentId,
        int userId,
        String department,
        int academicYear) {
}
