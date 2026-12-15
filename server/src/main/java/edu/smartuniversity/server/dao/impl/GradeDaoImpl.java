package edu.smartuniversity.server.dao.impl;

import edu.smartuniversity.server.dao.GradeDao;
import edu.smartuniversity.shared.models.Grade;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class GradeDaoImpl implements GradeDao {

    @Override
    public Optional<Grade> findByEnrollment(Connection connection, int enrollmentId) {
        String sql = "SELECT grade_id, enrollment_id, grade, remarks FROM grades WHERE enrollment_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, enrollmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find grade by enrollment", e);
        }
    }

    @Override
    public List<Grade> findByStudent(Connection connection, int studentId) {
        String sql = "SELECT g.grade_id, g.enrollment_id, g.grade, g.remarks " +
                "FROM grades g JOIN enrollments e ON g.enrollment_id = e.enrollment_id " +
                "WHERE e.student_id = ? ORDER BY g.grade_id";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Grade> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(mapRow(rs));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list grades by student", e);
        }
    }

    @Override
    public int insert(Connection connection, Grade grade) {
        String sql = "INSERT INTO grades (enrollment_id, grade, remarks) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, grade.enrollmentId());
            ps.setString(2, grade.grade());
            ps.setString(3, grade.remarks());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new RuntimeException("Failed to get generated grade id");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert grade", e);
        }
    }

    @Override
    public boolean update(Connection connection, Grade grade) {
        String sql = "UPDATE grades SET grade = ?, remarks = ? WHERE grade_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, grade.grade());
            ps.setString(2, grade.remarks());
            ps.setInt(3, grade.gradeId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update grade", e);
        }
    }

    private Grade mapRow(ResultSet rs) throws SQLException {
        return new Grade(
                rs.getInt("grade_id"),
                rs.getInt("enrollment_id"),
                rs.getString("grade"),
                rs.getString("remarks")
        );
    }
}
