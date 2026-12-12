package edu.smartuniversity.shared.models;

/**
 * Instructor-specific profile information attached to a {@link User} account.
 */
public record Instructor(
        int instructorId,
        int userId,
        String department) {
}
