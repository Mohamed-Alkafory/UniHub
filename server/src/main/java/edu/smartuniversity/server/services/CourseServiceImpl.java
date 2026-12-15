package edu.smartuniversity.server.services;

import edu.smartuniversity.server.connection.ConnectionFactory;
import edu.smartuniversity.server.dao.CourseDao;
import edu.smartuniversity.server.dao.impl.CourseDaoImpl;
import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.CourseDetails;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public final class CourseServiceImpl implements CourseService {

    private final ConnectionFactory connectionFactory;
    private final CourseDao courseDao;

    public CourseServiceImpl(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
        this.courseDao = new CourseDaoImpl();
    }

    @Override
    public List<CourseDetails> listCourses() throws ServiceException {
        try (Connection conn = connectionFactory.openConnection()) {
            List<Course> courses = courseDao.findAll(conn);
            List<CourseDetails> result = new ArrayList<>();
            for (Course c : courses) {
                int enrolled = courseDao.countActiveEnrollments(conn, c.courseId());
                String instructorName = getInstructorName(conn, c.instructorId());
                int available = Math.max(0, c.capacity() - enrolled);
                result.add(new CourseDetails(
                        c.courseId(), c.courseName(), c.description(), c.capacity(),
                        c.instructorId(), instructorName, c.schedule(), enrolled, available
                ));
            }
            return result;
        } catch (Exception e) {
            throw new ServiceException("INTERNAL_ERROR", "Failed to list courses", e);
        }
    }

    @Override
    public CourseDetails getCourseDetails(int courseId) throws ServiceException {
        try (Connection conn = connectionFactory.openConnection()) {
            Course c = courseDao.findById(conn, courseId)
                    .orElseThrow(() -> new ServiceException("NOT_FOUND", "Course not found"));
            int enrolled = courseDao.countActiveEnrollments(conn, c.courseId());
            String instructorName = getInstructorName(conn, c.instructorId());
            int available = Math.max(0, c.capacity() - enrolled);
            return new CourseDetails(
                    c.courseId(), c.courseName(), c.description(), c.capacity(),
                    c.instructorId(), instructorName, c.schedule(), enrolled, available
            );
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("INTERNAL_ERROR", "Failed to get course details", e);
        }
    }

    private String getInstructorName(Connection conn, Integer instructorId) throws Exception {
        if (instructorId == null) return null;
        String sql = "SELECT u.full_name FROM instructors i JOIN users u ON i.user_id = u.user_id WHERE i.instructor_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, instructorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("full_name");
            }
        }
        return null;
    }
}
