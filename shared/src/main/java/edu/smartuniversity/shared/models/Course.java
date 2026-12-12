package edu.smartuniversity.shared.models;

/**
 * A course offered by the university.
 *
 * @param courseId     primary key
 * @param courseName   display name
 * @param description  syllabus summary
 * @param capacity     maximum number of enrolled students
 * @param instructorId assigned instructor, or {@code null} when unassigned
 * @param schedule     human-readable schedule (required by the course details screen)
 */
public record Course(
        int courseId,
        String courseName,
        String description,
        int capacity,
        Integer instructorId,
        String schedule) {
}
