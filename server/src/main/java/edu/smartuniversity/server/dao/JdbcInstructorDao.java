package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.Instructor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * JDBC implementation of {@link InstructorDao} against the {@code instructors} table.
 */
public final class JdbcInstructorDao implements InstructorDao {

    private static final String COLUMNS = "instructor_id, user_id, department";

    @Override
    public Optional<Instructor> findById(Connection connection, int instructorId) {
        String sql = "SELECT " + COLUMNS + " FROM instructors WHERE instructor_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, instructorId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readInstructor(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("reading instructor " + instructorId, e);
        }
    }

    @Override
    public Optional<Instructor> findByUserId(Connection connection, int userId) {
        String sql = "SELECT " + COLUMNS + " FROM instructors WHERE user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readInstructor(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("reading instructor of user " + userId, e);
        }
    }

    @Override
    public int insert(Connection connection, Instructor instructor) {
        String sql = "INSERT INTO instructors (user_id, department) VALUES (?, ?)";
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, instructor.userId());
            statement.setString(2, instructor.department());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The insert returned no generated key.");
                }
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap(
                    "creating instructor for user " + instructor.userId(), e);
        }
    }

    @Override
    public boolean update(Connection connection, Instructor instructor) {
        String sql = "UPDATE instructors SET department = ? WHERE instructor_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, instructor.department());
            statement.setInt(2, instructor.instructorId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw DataAccessException.wrap("updating instructor " + instructor.instructorId(), e);
        }
    }

    private static Instructor readInstructor(ResultSet rows) throws SQLException {
        return new Instructor(
                rows.getInt("instructor_id"),
                rows.getInt("user_id"),
                rows.getString("department"));
    }
}
