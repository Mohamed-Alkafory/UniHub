package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.Grade;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link GradeDao} against the {@code grades} table.
 *
 * <p>One grade per enrollment (unique key on {@code enrollment_id}), so {@link #update} changes
 * the existing row instead of adding a second one.</p>
 */
public final class JdbcGradeDao implements GradeDao {

    private static final String COLUMNS = "grade_id, enrollment_id, grade, remarks";

    @Override
    public Optional<Grade> findByEnrollment(Connection connection, int enrollmentId) {
        String sql = "SELECT " + COLUMNS + " FROM grades WHERE enrollment_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, enrollmentId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readGrade(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap(
                    "reading the grade of enrollment " + enrollmentId, e);
        }
    }

    @Override
    public List<Grade> findByStudent(Connection connection, int studentId) {
        String sql = "SELECT g.grade_id, g.enrollment_id, g.grade, g.remarks "
                + "FROM grades g JOIN enrollments e ON e.enrollment_id = g.enrollment_id "
                + "WHERE e.student_id = ? ORDER BY g.grade_id";
        List<Grade> grades = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    grades.add(readGrade(rows));
                }
                return grades;
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("listing the grades of student " + studentId, e);
        }
    }

    @Override
    public int insert(Connection connection, Grade grade) {
        String sql = "INSERT INTO grades (enrollment_id, grade, remarks) VALUES (?, ?, ?)";
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, grade.enrollmentId());
            statement.setString(2, grade.grade());
            statement.setString(3, grade.remarks());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The insert returned no generated key.");
                }
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap(
                    "recording the grade of enrollment " + grade.enrollmentId(), e);
        }
    }

    @Override
    public boolean update(Connection connection, Grade grade) {
        String sql = "UPDATE grades SET grade = ?, remarks = ? WHERE grade_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, grade.grade());
            statement.setString(2, grade.remarks());
            statement.setInt(3, grade.gradeId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw DataAccessException.wrap("updating grade " + grade.gradeId(), e);
        }
    }

    private static Grade readGrade(ResultSet rows) throws SQLException {
        return new Grade(
                rows.getInt("grade_id"),
                rows.getInt("enrollment_id"),
                rows.getString("grade"),
                rows.getString("remarks"));
    }
}
