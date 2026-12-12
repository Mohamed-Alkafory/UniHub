package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.Grade;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Data access for the {@code grades} table. TODO(db): implement.
 */
public interface GradeDao {

    Optional<Grade> findByEnrollment(Connection connection, int enrollmentId);

    List<Grade> findByStudent(Connection connection, int studentId);

    /** Inserts and returns the generated grade id. */
    int insert(Connection connection, Grade grade);

    boolean update(Connection connection, Grade grade);
}
