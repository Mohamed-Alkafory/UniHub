package edu.smartuniversity.shared.models;

/**
 * Read model for the administrator registration summary / report screen.
 */
public record RegistrationSummary(
        int courseId,
        String courseName,
        String instructorName,
        int capacity,
        int enrolledCount,
        int availableSeats) {
}
