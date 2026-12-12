package edu.smartuniversity.shared.models;

/**
 * Read model for the student academic results screen: a grade together with its course.
 */
public record GradeRecord(
        int enrollmentId,
        int courseId,
        String courseName,
        String grade,
        String remarks) {
}
