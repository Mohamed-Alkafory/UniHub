package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.Instructor;

import java.sql.Connection;
import java.util.Optional;

/**
 * Data access for the {@code instructors} table. TODO(db): implement.
 */
public interface InstructorDao {

    Optional<Instructor> findById(Connection connection, int instructorId);

    Optional<Instructor> findByUserId(Connection connection, int userId);

    /** Inserts and returns the generated instructor id. */
    int insert(Connection connection, Instructor instructor);

    boolean update(Connection connection, Instructor instructor);
}
