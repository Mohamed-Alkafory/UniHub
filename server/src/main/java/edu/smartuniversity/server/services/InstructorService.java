package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.EnrolledStudent;

import java.util.List;

/**
 * Instructor-facing reads. Identity always comes from the signed-in user id, and every course
 * lookup is checked against the instructor's assignments.
 */
public interface InstructorService {

    /** Courses assigned to the signed-in instructor. */
    List<CourseDetails> listAssignedCourses(int userId) throws ServiceException;

    /**
     * Enrolled students (class list) for one of the instructor's courses.
     *
     * @throws ServiceException {@code NOT_FOUND}, {@code FORBIDDEN}
     */
    List<EnrolledStudent> listClassList(int userId, int courseId) throws ServiceException;

    /**
     * Course details plus the class list, for the enrollment overview screen.
     *
     * @throws ServiceException {@code NOT_FOUND}, {@code FORBIDDEN}
     */
    CourseEnrollment getCourseEnrollment(int userId, int courseId) throws ServiceException;

    /** Response payload of {@code GET_COURSE_ENROLLMENT}. */
    record CourseEnrollment(CourseDetails courseDetails, List<EnrolledStudent> enrolledStudents) {
    }
}
