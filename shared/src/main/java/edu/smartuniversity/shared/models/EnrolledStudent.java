package edu.smartuniversity.shared.models;

/**
 * Read model for an instructor's class list and grade-entry screen.
 */
public record EnrolledStudent(
        int studentId,
        String fullName,
        String department,
        int academicYear,
        int enrollmentId,
        EnrollmentStatus status,
        String grade,
        String remarks) {
}
