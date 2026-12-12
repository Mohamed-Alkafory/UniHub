package edu.smartuniversity.shared.models;

/**
 * A grade for one enrollment. {@code grade} is kept as text so letter grades (e.g. "A") and
 * numeric grades (e.g. "92") are both possible.
 */
public record Grade(
        int gradeId,
        int enrollmentId,
        String grade,
        String remarks) {
}
