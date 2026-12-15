package edu.smartuniversity.server.dao.impl;

import edu.smartuniversity.server.dao.CourseDao;
import edu.smartuniversity.shared.models.Course;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class CourseDaoImpl implements CourseDao {

    @Override
    public List<Course> findAll(Connection connection) {
        String sql = "SELECT course_id, course_name, description, capacity, instructor_id, schedule FROM courses ORDER BY course_id";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Course> out = new ArrayList<>();
            while (rs.next()) {
                out.add(mapRow(rs));
            }
            return out;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list courses", e);
        }
    }

    @Override
    public Optional<Course> findById(Connection connection, int courseId) {
        String sql = "SELECT course_id, course_name, description, capacity, instructor_id, schedule FROM courses WHERE course_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find course", e);
        }
    }

    @Override
    public int insert(Connection connection, Course course) {
        String sql = "INSERT INTO courses (course_name, description, capacity, instructor_id, schedule) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, course.courseName());
            ps.setString(2, course.description());
            ps.setInt(3, course.capacity());
            if (course.instructorId() == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, course.instructorId());
            }
            ps.setString(5, course.schedule());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new RuntimeException("Failed to get generated course id");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert course", e);
        }
    }

    @Override
    public boolean update(Connection connection, Course course) {
        String sql = "UPDATE courses SET course_name = ?, description = ?, capacity = ?, schedule = ? WHERE course_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, course.courseName());
            ps.setString(2, course.description());
            ps.setInt(3, course.capacity());
            ps.setString(4, course.schedule());
            ps.setInt(5, course.courseId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update course", e);
        }
    }

    @Override
    public boolean delete(Connection connection, int courseId) {
        String sql = "DELETE FROM courses WHERE course_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, courseId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete course", e);
        }
    }

    @Override
    public boolean assignInstructor(Connection connection, int courseId, Integer instructorId) {
        String sql = "UPDATE courses SET instructor_id = ? WHERE course_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (instructorId == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, instructorId);
            }
            ps.setInt(2, courseId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to assign instructor", e);
        }
    }

    @Override
    public int countActiveEnrollments(Connection connection, int courseId) {
        String sql = "SELECT COUNT(*) AS cnt FROM enrollments WHERE course_id = ? AND status = 'ENROLLED'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("cnt");
                }
                return 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count enrollments", e);
        }
    }

    private Course mapRow(ResultSet rs) throws SQLException {
        Integer instructorId = rs.getObject("instructor_id", Integer.class);
        return new Course(
                rs.getInt("course_id"),
                rs.getString("course_name"),
                rs.getString("description"),
                rs.getInt("capacity"),
                instructorId,
                rs.getString("schedule")
        );
    }
}
