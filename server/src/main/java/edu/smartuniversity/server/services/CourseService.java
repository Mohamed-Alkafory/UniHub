package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.CourseDetails;

import java.util.List;

/**
 * Read operations for courses, used by the course list and course details screens.
 */
public interface CourseService {

    /**
     * Courses with instructor name and seat counts, for the course list screen.
     *
     * @param search optional text; when not blank, only courses whose name contains it
     *               (ignoring case) are returned
     */
    List<CourseDetails> listCourses(String search) throws ServiceException;

    /** One course with instructor name and seat counts, for the course details screen. */
    CourseDetails getCourseDetails(int courseId) throws ServiceException;
}
