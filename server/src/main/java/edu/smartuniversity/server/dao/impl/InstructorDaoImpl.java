package edu.smartuniversity.server.dao.impl;

import edu.smartuniversity.server.dao.InstructorDao;
import edu.smartuniversity.shared.models.Instructor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public final class InstructorDaoImpl implements InstructorDao {

    @Override
    public Optional<Instructor> findById(Connection connection, int instructorId) {
        String sql = "SELECT instructor_id, user_id, department FROM instructors WHERE instructor_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, instructorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Instructor(rs.getInt("instructor_id"), rs.getInt("user_id"), rs.getString("department")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find instructor", e);
        }
    }

    @Override
    public Optional<Instructor> findByUserId(Connection connection, int userId) {
        String sql = "SELECT instructor_id, user_id, department FROM instructors WHERE user_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Instructor(rs.getInt("instructor_id"), rs.getInt("user_id"), rs.getString("department")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find instructor by userId", e);
        }
    }

    @Override
    public int insert(Connection connection, Instructor instructor) {
        String sql = "INSERT INTO instructors (user_id, department) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, instructor.userId());
            ps.setString(2, instructor.department());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            throw new RuntimeException("Failed to get generated instructor id");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert instructor", e);
        }
    }

    @Override
    public boolean update(Connection connection, Instructor instructor) {
        String sql = "UPDATE instructors SET department = ? WHERE instructor_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, instructor.department());
            ps.setInt(2, instructor.instructorId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update instructor", e);
        }
    }
}
