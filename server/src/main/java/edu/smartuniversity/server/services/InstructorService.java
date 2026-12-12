package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.EnrolledStudent;

import java.util.List;

/**
 * Instructor-facing reads. TODO(logic): implement.
 */
public interface InstructorService {

    /** Courses assigned to the instructor. */
    List<CourseDetails> listAssignedCourses(int instructorId) throws ServiceException;

    /** Enrolled students (class list) for one of the instructor's courses. */
    List<EnrolledStudent> listClassList(int courseId) throws ServiceException;
}
