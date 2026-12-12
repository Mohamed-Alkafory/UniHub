package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.EnrolledStudent;
import edu.smartuniversity.shared.models.GradeRecord;

import java.util.List;

/**
 * Grade entry and academic results. TODO(logic): implement.
 */
public interface GradeService {

    /** Grades for all of a student's enrollments, for the academic results screen. */
    List<GradeRecord> listStudentGrades(int studentId) throws ServiceException;

    /** Class list with current grades, for the instructor grade-entry screen. */
    List<EnrolledStudent> listCourseGrades(int courseId) throws ServiceException;

    /** Inserts or updates the grade for an enrollment. */
    void saveGrade(int enrollmentId, String grade, String remarks) throws ServiceException;
}
