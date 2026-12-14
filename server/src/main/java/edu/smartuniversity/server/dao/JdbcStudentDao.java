package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.Student;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * JDBC implementation of {@link StudentDao} against the {@code students} table.
 *
 * <p>{@code user_id} is unique, so a student row is one-to-one with its {@code users} row.</p>
 */
public final class JdbcStudentDao implements StudentDao {

    private static final String COLUMNS = "student_id, user_id, department, academic_year";

    @Override
    public Optional<Student> findById(Connection connection, int studentId) {
        String sql = "SELECT " + COLUMNS + " FROM students WHERE student_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readStudent(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("reading student " + studentId, e);
        }
    }

    @Override
    public Optional<Student> findByUserId(Connection connection, int userId) {
        String sql = "SELECT " + COLUMNS + " FROM students WHERE user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readStudent(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("reading student of user " + userId, e);
        }
    }

    @Override
    public int insert(Connection connection, Student student) {
        String sql = "INSERT INTO students (user_id, department, academic_year) VALUES (?, ?, ?)";
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, student.userId());
            statement.setString(2, student.department());
            statement.setInt(3, student.academicYear());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The insert returned no generated key.");
                }
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("creating student for user " + student.userId(), e);
        }
    }

    @Override
    public boolean update(Connection connection, Student student) {
        String sql = "UPDATE students SET department = ?, academic_year = ? WHERE student_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, student.department());
            statement.setInt(2, student.academicYear());
            statement.setInt(3, student.studentId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw DataAccessException.wrap("updating student " + student.studentId(), e);
        }
    }

    private static Student readStudent(ResultSet rows) throws SQLException {
        return new Student(
                rows.getInt("student_id"),
                rows.getInt("user_id"),
                rows.getString("department"),
                rows.getInt("academic_year"));
    }
}
