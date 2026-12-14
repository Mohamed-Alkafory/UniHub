package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link EnrollmentDao} against the {@code enrollments} table.
 *
 * <p>Only {@code ENROLLED} rows count as active: a student who dropped a course may register
 * again, and the unique key on {@code (student_id, course_id)} means the dropped row is reused
 * through {@link #updateStatus} rather than inserted a second time.</p>
 */
public final class JdbcEnrollmentDao implements EnrollmentDao {

    private static final String COLUMNS =
            "enrollment_id, student_id, course_id, enrollment_date, status";

    @Override
    public boolean existsActive(Connection connection, int studentId, int courseId) {
        String sql = "SELECT 1 FROM enrollments WHERE student_id = ? AND course_id = ? "
                + "AND status = 'ENROLLED' LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, courseId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap(
                    "checking the active enrollment of student " + studentId
                            + " in course " + courseId, e);
        }
    }

    @Override
    public Optional<Enrollment> findById(Connection connection, int enrollmentId) {
        String sql = "SELECT " + COLUMNS + " FROM enrollments WHERE enrollment_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, enrollmentId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readEnrollment(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("reading enrollment " + enrollmentId, e);
        }
    }

    @Override
    public Optional<Enrollment> findActive(Connection connection, int studentId, int courseId) {
        String sql = "SELECT " + COLUMNS + " FROM enrollments WHERE student_id = ? "
                + "AND course_id = ? AND status = 'ENROLLED' ORDER BY enrollment_id DESC LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, courseId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readEnrollment(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap(
                    "reading the active enrollment of student " + studentId
                            + " in course " + courseId, e);
        }
    }

    @Override
    public List<Enrollment> findByStudent(Connection connection, int studentId) {
        String sql = "SELECT " + COLUMNS + " FROM enrollments WHERE student_id = ? "
                + "ORDER BY enrollment_date DESC, enrollment_id DESC";
        return readAll(connection, sql, studentId, "listing the enrollments of student " + studentId);
    }

    @Override
    public List<Enrollment> findByCourse(Connection connection, int courseId) {
        String sql = "SELECT " + COLUMNS + " FROM enrollments WHERE course_id = ? "
                + "ORDER BY enrollment_date DESC, enrollment_id DESC";
        return readAll(connection, sql, courseId, "listing the enrollments of course " + courseId);
    }

    @Override
    public int insert(Connection connection, Enrollment enrollment) {
        String sql = "INSERT INTO enrollments (student_id, course_id, enrollment_date, status) "
                + "VALUES (?, ?, ?, ?)";
        LocalDate enrollmentDate = enrollment.enrollmentDate() == null
                ? LocalDate.now()
                : enrollment.enrollmentDate();
        EnrollmentStatus status = enrollment.status() == null
                ? EnrollmentStatus.ENROLLED
                : enrollment.status();
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, enrollment.studentId());
            statement.setInt(2, enrollment.courseId());
            statement.setDate(3, Date.valueOf(enrollmentDate));
            statement.setString(4, status.name());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The insert returned no generated key.");
                }
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap(
                    "enrolling student " + enrollment.studentId()
                            + " in course " + enrollment.courseId(), e);
        }
    }

    @Override
    public boolean updateStatus(Connection connection, int enrollmentId, EnrollmentStatus status) {
        String sql = "UPDATE enrollments SET status = ? WHERE enrollment_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, enrollmentId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw DataAccessException.wrap("changing the status of enrollment " + enrollmentId, e);
        }
    }

    private static List<Enrollment> readAll(
            Connection connection, String sql, int id, String operation) {
        List<Enrollment> enrollments = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    enrollments.add(readEnrollment(rows));
                }
                return enrollments;
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap(operation, e);
        }
    }

    private static Enrollment readEnrollment(ResultSet rows) throws SQLException {
        Date enrollmentDate = rows.getDate("enrollment_date");
        return new Enrollment(
                rows.getInt("enrollment_id"),
                rows.getInt("student_id"),
                rows.getInt("course_id"),
                enrollmentDate == null ? null : enrollmentDate.toLocalDate(),
                EnrollmentStatus.valueOf(rows.getString("status")));
    }
}
