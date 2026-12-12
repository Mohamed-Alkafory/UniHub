package edu.smartuniversity.shared.models;

import java.time.LocalDate;

/**
 * A student's registration in a course.
 */
public record Enrollment(
        int enrollmentId,
        int studentId,
        int courseId,
        LocalDate enrollmentDate,
        EnrollmentStatus status) {
}
