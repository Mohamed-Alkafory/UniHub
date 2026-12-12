package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.CourseDetails;

import java.util.List;

/**
 * Student registration rules. TODO(logic): implement.
 *
 * <p>Registration must, inside one transaction: verify the student exists, reject a duplicate
 * active enrollment, count active enrollments against capacity, then insert. The last-seat race is
 * guarded by {@code CourseLockManager} and the database transaction.</p>
 */
public interface EnrollmentService {

    /**
     * @throws ServiceException when the course is full, already registered, or unknown
     */
    void registerCourse(int studentId, int courseId) throws ServiceException;

    /**
     * @throws ServiceException when no active enrollment exists
     */
    void dropCourse(int studentId, int courseId) throws ServiceException;

    /** Courses the student is currently enrolled in. */
    List<CourseDetails> listRegisteredCourses(int studentId) throws ServiceException;
}
