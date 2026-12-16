package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.Enrollment;

import java.util.List;

/**
 * Student registration rules. The student is resolved from the signed-in user id; callers never
 * pass a student id from the request.
 *
 * <p>Registration runs inside one transaction: the student and course must exist, the course must
 * not already be active for this student, a seat must be available, then the enrollment is inserted
 * or reactivated. The last-seat race is serialized by {@code CourseLockManager} and the database
 * transaction.</p>
 */
public interface EnrollmentService {

    /**
     * Registers the signed-in student in a course.
     *
     * @return the active enrollment, so the handler can send {@code enrollmentId} and
     *         {@code ENROLLED}
     * @throws ServiceException {@code ALREADY_REGISTERED}, {@code COURSE_FULL}, {@code NOT_FOUND}
     */
    Enrollment registerCourse(int userId, int courseId) throws ServiceException;

    /**
     * Drops the student's active enrollment, keeping the row with status {@code DROPPED} so a later
     * registration can reuse it without violating the unique (student_id, course_id) key.
     *
     * @throws ServiceException {@code NOT_REGISTERED}
     */
    void dropCourse(int userId, int courseId) throws ServiceException;

    /** Courses the signed-in student is currently enrolled in. */
    List<CourseDetails> listRegisteredCourses(int userId) throws ServiceException;
}
