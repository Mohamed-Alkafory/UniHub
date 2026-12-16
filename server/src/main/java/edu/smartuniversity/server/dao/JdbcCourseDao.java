package edu.smartuniversity.server.dao;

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

/**
 * JDBC implementation of {@link CourseDao} against the {@code courses} table.
 *
 * <p>{@code instructor_id} is nullable: a course exists before an instructor is assigned, so it is
 * written with {@link java.sql.Types#INTEGER} when the model holds {@code null}.</p>
 */
public final class JdbcCourseDao implements CourseDao {

    private static final String COLUMNS =
            "course_id, course_name, description, capacity, instructor_id, schedule";

    @Override
    public List<Course> findAll(Connection connection) {
        String sql = "SELECT " + COLUMNS + " FROM courses ORDER BY course_id";
        List<Course> courses = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                courses.add(readCourse(rows));
            }
            return courses;
        } catch (SQLException e) {
            throw DataAccessException.wrap("listing courses", e);
        }
    }

    @Override
    public Optional<Course> findById(Connection connection, int courseId) {
        String sql = "SELECT " + COLUMNS + " FROM courses WHERE course_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, courseId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readCourse(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("reading course " + courseId, e);
        }
    }

    @Override
    public int insert(Connection connection, Course course) {
        String sql = "INSERT INTO courses (course_name, description, capacity, instructor_id, "
                + "schedule) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, course.courseName());
            statement.setString(2, course.description());
            statement.setInt(3, course.capacity());
            setNullableInstructor(statement, 4, course.instructorId());
            statement.setString(5, course.schedule());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The insert returned no generated key.");
                }
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("creating course '" + course.courseName() + "'", e);
        }
    }

    @Override
    public boolean update(Connection connection, Course course) {
        String sql = "UPDATE courses SET course_name = ?, description = ?, capacity = ?, "
                + "instructor_id = ?, schedule = ? WHERE course_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, course.courseName());
            statement.setString(2, course.description());
            statement.setInt(3, course.capacity());
            setNullableInstructor(statement, 4, course.instructorId());
            statement.setString(5, course.schedule());
            statement.setInt(6, course.courseId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw DataAccessException.wrap("updating course " + course.courseId(), e);
        }
    }

    @Override
    public boolean delete(Connection connection, int courseId) {
        String sql = "DELETE FROM courses WHERE course_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, courseId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw DataAccessException.wrap("deleting course " + courseId, e);
        }
    }

    @Override
    public boolean assignInstructor(Connection connection, int courseId, Integer instructorId) {
        String sql = "UPDATE courses SET instructor_id = ? WHERE course_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            setNullableInstructor(statement, 1, instructorId);
            statement.setInt(2, courseId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw DataAccessException.wrap("assigning the instructor of course " + courseId, e);
        }
    }

    @Override
    public int countActiveEnrollments(Connection connection, int courseId) {
        String sql = "SELECT COUNT(*) FROM enrollments WHERE course_id = ? AND status = 'ENROLLED'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, courseId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap(
                    "counting the active enrollments of course " + courseId, e);
        }
    }

    private static void setNullableInstructor(
            PreparedStatement statement, int index, Integer instructorId) throws SQLException {
        if (instructorId == null) {
            statement.setNull(index, Types.INTEGER);
        } else {
            statement.setInt(index, instructorId);
        }
    }

    private static Course readCourse(ResultSet rows) throws SQLException {
        int instructorId = rows.getInt("instructor_id");
        Integer nullableInstructor = rows.wasNull() ? null : Integer.valueOf(instructorId);
        return new Course(
                rows.getInt("course_id"),
                rows.getString("course_name"),
                rows.getString("description"),
                rows.getInt("capacity"),
                nullableInstructor,
                rows.getString("schedule"));
    }
}
