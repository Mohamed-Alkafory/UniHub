package edu.smartuniversity.server.dao.impl;

import edu.smartuniversity.server.dao.StudentDao;
import edu.smartuniversity.shared.models.Student;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public final class StudentDaoImpl implements StudentDao {

    @Override
    public Optional<Student> findById(Connection connection, int studentId) {
        String sql = "SELECT student_id, user_id, department, academic_year FROM students WHERE student_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Student(rs.getInt("student_id"), rs.getInt("user_id"), rs.getString("department"), rs.getInt("academic_year")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find student", e);
        }
    }

    @Override
    public Optional<Student> findByUserId(Connection connection, int userId) {
        String sql = "SELECT student_id, user_id, department, academic_year FROM students WHERE user_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Student(rs.getInt("student_id"), rs.getInt("user_id"), rs.getString("department"), rs.getInt("academic_year")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find student by userId", e);
        }
    }

    @Override
    public int insert(Connection connection, Student student) {
        String sql = "INSERT INTO students (user_id, department, academic_year) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, student.userId());
            ps.setString(2, student.department());
            ps.setInt(3, student.academicYear());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            throw new RuntimeException("Failed to get generated student id");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert student", e);
        }
    }

    @Override
    public boolean update(Connection connection, Student student) {
        String sql = "UPDATE students SET department = ?, academic_year = ? WHERE student_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, student.department());
            ps.setInt(2, student.academicYear());
            ps.setInt(3, student.studentId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update student", e);
        }
    }
}
