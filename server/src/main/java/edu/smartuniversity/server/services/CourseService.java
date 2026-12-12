package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.CourseDetails;

import java.util.List;

/**
 * Read operations for courses. TODO(logic): implement.
 */
public interface CourseService {

    /** All courses with instructor name and seat counts, for the course list screen. */
    List<CourseDetails> listCourses() throws ServiceException;

    /** One course with instructor name and seat counts, for the course details screen. */
    CourseDetails getCourseDetails(int courseId) throws ServiceException;
}
