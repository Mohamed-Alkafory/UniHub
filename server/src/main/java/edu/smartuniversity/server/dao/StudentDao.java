package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.Student;

import java.sql.Connection;
import java.util.Optional;

/**
 * Data access for the {@code students} table. TODO(db): implement.
 */
public interface StudentDao {

    Optional<Student> findById(Connection connection, int studentId);

    Optional<Student> findByUserId(Connection connection, int userId);

    /** Inserts and returns the generated student id. */
    int insert(Connection connection, Student student);

    boolean update(Connection connection, Student student);
}
