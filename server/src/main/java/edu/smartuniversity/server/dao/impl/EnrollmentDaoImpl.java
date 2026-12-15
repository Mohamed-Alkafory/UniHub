package edu.smartuniversity.server.dao.impl;

import edu.smartuniversity.server.dao.EnrollmentDao;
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

public final class EnrollmentDaoImpl implements EnrollmentDao {

    @Override
    public boolean existsActive(Connection connection, int studentId, int courseId) {
        String sql = "SELECT 1 FROM enrollments WHERE student_id = ? AND course_id = ? AND status = 'ENROLLED' LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check active enrollment", e);
        }
    }

    @Override
    public Optional<Enrollment> findActive(Connection connection, int studentId, int courseId) {
        String sql = "SELECT enrollment_id, student_id, course_id, enrollment_date, status FROM enrollments WHERE student_id = ? AND course_id = ? AND status = 'ENROLLED' LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find active enrollment", e);
        }
    }

    @Override
    public List<Enrollment> findByStudent(Connection connection, int studentId) {
        String sql = "SELECT enrollment_id, student_id, course_id, enrollment_date, status FROM enrollments WHERE student_id = ? ORDER BY enrollment_id";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Enrollment> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(mapRow(rs));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list enrollments by student", e);
        }
    }

    @Override
    public List<Enrollment> findByCourse(Connection connection, int courseId) {
        String sql = "SELECT enrollment_id, student_id, course_id, enrollment_date, status FROM enrollments WHERE course_id = ? ORDER BY enrollment_id";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Enrollment> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(mapRow(rs));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list enrollments by course", e);
        }
    }

    @Override
    public int insert(Connection connection, Enrollment enrollment) {
        String sql = "INSERT INTO enrollments (student_id, course_id, enrollment_date, status) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, enrollment.studentId());
            ps.setInt(2, enrollment.courseId());
            LocalDate d = enrollment.enrollmentDate() == null ? LocalDate.now() : enrollment.enrollmentDate();
            ps.setDate(3, Date.valueOf(d));
            ps.setString(4, enrollment.status() == null ? "ENROLLED" : enrollment.status().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new RuntimeException("Failed to get generated enrollment id");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert enrollment", e);
        }
    }

    @Override
    public boolean updateStatus(Connection connection, int enrollmentId, EnrollmentStatus status) {
        String sql = "UPDATE enrollments SET status = ? WHERE enrollment_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, enrollmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update enrollment status", e);
        }
    }

    private Enrollment mapRow(ResultSet rs) throws SQLException {
        Date d = rs.getDate("enrollment_date");
        return new Enrollment(
                rs.getInt("enrollment_id"),
                rs.getInt("student_id"),
                rs.getInt("course_id"),
                d == null ? null : d.toLocalDate(),
                EnrollmentStatus.valueOf(rs.getString("status"))
        );
    }
}
