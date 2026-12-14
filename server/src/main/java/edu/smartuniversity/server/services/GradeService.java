package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.Grade;
import edu.smartuniversity.shared.models.GradeRecord;

import java.util.List;

/**
 * Academic results and grade entry. Identity always comes from the signed-in user id.
 */
public interface GradeService {

    /** Grades for all of the signed-in student's enrollments. */
    List<GradeRecord> listStudentGrades(int userId) throws ServiceException;

    /**
     * Inserts or updates the grade of an enrollment in one of the instructor's courses. A course
     * assigned to another instructor is rejected, and so is a dropped enrollment.
     *
     * @throws ServiceException {@code NOT_FOUND}, {@code FORBIDDEN}, {@code NOT_REGISTERED},
     *         {@code INVALID_GRADE}
     */
    Grade saveGrade(int userId, int enrollmentId, String grade, String remarks)
            throws ServiceException;
}
