package edu.smartuniversity.shared.models;

/**
 * Read model for the course list and course details screens: a course plus its instructor name
 * and live seat counts.
 *
 * @param courseId       course primary key
 * @param courseName     display name
 * @param description    syllabus summary
 * @param capacity       maximum number of students
 * @param instructorId   assigned instructor id, or {@code null}
 * @param instructorName assigned instructor's full name, or {@code null}
 * @param schedule       human-readable schedule
 * @param enrolledCount  number of active (ENROLLED) students
 * @param availableSeats {@code capacity - enrolledCount}, never negative
 */
public record CourseDetails(
        int courseId,
        String courseName,
        String description,
        int capacity,
        Integer instructorId,
        String instructorName,
        String schedule,
        int enrolledCount,
        int availableSeats) {
}
