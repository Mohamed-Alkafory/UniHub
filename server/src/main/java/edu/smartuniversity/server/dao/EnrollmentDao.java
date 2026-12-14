package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Data access for the {@code enrollments} table. TODO(db): implement.
 */
public interface EnrollmentDao {

    /** True when the student already has an active enrollment in the course. */
    boolean existsActive(Connection connection, int studentId, int courseId);

    Optional<Enrollment> findById(Connection connection, int enrollmentId);

    Optional<Enrollment> findActive(Connection connection, int studentId, int courseId);

    List<Enrollment> findByStudent(Connection connection, int studentId);

    List<Enrollment> findByCourse(Connection connection, int courseId);

    /** Inserts and returns the generated enrollment id. */
    int insert(Connection connection, Enrollment enrollment);

    boolean updateStatus(Connection connection, int enrollmentId, EnrollmentStatus status);
}
