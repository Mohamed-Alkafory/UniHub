package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.Course;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Data access for the {@code courses} table. TODO(db): implement.
 */
public interface CourseDao {

    List<Course> findAll(Connection connection);

    Optional<Course> findById(Connection connection, int courseId);

    /** Inserts and returns the generated course id. */
    int insert(Connection connection, Course course);

    boolean update(Connection connection, Course course);

    boolean delete(Connection connection, int courseId);

    /** Assigns an instructor, or passes {@code null} to unassign. */
    boolean assignInstructor(Connection connection, int courseId, Integer instructorId);

    /** Counts active (ENROLLED) enrollments for a course. */
    int countActiveEnrollments(Connection connection, int courseId);
}
