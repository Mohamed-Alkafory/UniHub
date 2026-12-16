package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.CourseDao;
import edu.smartuniversity.server.dao.EnrollmentDao;
import edu.smartuniversity.server.dao.GradeDao;
import edu.smartuniversity.server.dao.InstructorDao;
import edu.smartuniversity.server.dao.StudentDao;
import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Grade;
import edu.smartuniversity.shared.models.GradeRecord;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.Student;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Academic results and grade entry, backed by {@link GradeDao}, {@link EnrollmentDao},
 * {@link CourseDao} and {@link InstructorDao}.
 */
public final class GradeServiceImpl implements GradeService {

    /** Same rule as the client's validation: A-F with an optional + or -, or a number 0-100. */
    private static final Pattern LETTER_GRADE = Pattern.compile("^[A-Fa-f][+-]?$");

    private final StudentDao studentDao;
    private final CourseDao courseDao;
    private final EnrollmentDao enrollmentDao;
    private final GradeDao gradeDao;
    private final InstructorDao instructorDao;
    private final ConnectionProvider connections;

    public GradeServiceImpl(StudentDao studentDao, CourseDao courseDao,
                            EnrollmentDao enrollmentDao, GradeDao gradeDao,
                            InstructorDao instructorDao, ConnectionProvider connections) {
        this.studentDao = studentDao;
        this.courseDao = courseDao;
        this.enrollmentDao = enrollmentDao;
        this.gradeDao = gradeDao;
        this.instructorDao = instructorDao;
        this.connections = connections;
    }

    @Override
    public List<GradeRecord> listStudentGrades(int userId) throws ServiceException {
        try (Connection connection = connections.open()) {
            Student student = studentDao.findByUserId(connection, userId)
                    .orElseThrow(() -> new ServiceException("Student not found.", "NOT_FOUND"));

            List<GradeRecord> records = new ArrayList<>();
            for (Enrollment enrollment : enrollmentDao.findByStudent(connection,
                    student.studentId())) {
                if (enrollment.status() == EnrollmentStatus.DROPPED) {
                    continue;
                }
                String courseName = courseDao.findById(connection, enrollment.courseId())
                        .map(Course::courseName)
                        .orElse(null);
                Optional<Grade> grade = gradeDao.findByEnrollment(
                        connection, enrollment.enrollmentId());
                records.add(new GradeRecord(
                        enrollment.enrollmentId(),
                        enrollment.courseId(),
                        courseName,
                        grade.map(Grade::grade).orElse(null),
                        grade.map(Grade::remarks).orElse(null)));
            }
            return records;
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not load the grades.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    @Override
    public Grade saveGrade(int userId, int enrollmentId, String grade, String remarks)
            throws ServiceException {
        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                Instructor instructor = instructor(connection, userId);
                Enrollment enrollment = enrollmentDao.findById(connection, enrollmentId)
                        .orElseThrow(() -> new ServiceException(
                                "Enrollment not found.", "NOT_FOUND"));
                if (enrollment.status() == EnrollmentStatus.DROPPED) {
                    throw new ServiceException(
                            "That enrollment was dropped.", "NOT_REGISTERED");
                }

                Course course = courseDao.findById(connection, enrollment.courseId())
                        .orElseThrow(() -> new ServiceException(
                                "Course not found.", "NOT_FOUND"));
                if (course.instructorId() == null
                        || course.instructorId() != instructor.instructorId()) {
                    throw new ServiceException(
                            "That course is not assigned to you.", "FORBIDDEN");
                }

                String normalizedGrade = validateGrade(grade);

                Grade saved;
                Optional<Grade> existing = gradeDao.findByEnrollment(connection, enrollmentId);
                if (existing.isPresent()) {
                    Grade updated = new Grade(existing.get().gradeId(), enrollmentId,
                            normalizedGrade, remarks);
                    if (!gradeDao.update(connection, updated)) {
                        throw new ServiceException(
                                "Could not save the grade.", ServiceException.INTERNAL_ERROR);
                    }
                    saved = updated;
                } else {
                    int gradeId = gradeDao.insert(connection, new Grade(
                            0, enrollmentId, normalizedGrade, remarks));
                    saved = new Grade(gradeId, enrollmentId, normalizedGrade, remarks);
                }

                connection.commit();
                return saved;
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new ServiceException(
                        "Could not save the grade.", ServiceException.INTERNAL_ERROR, e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not save the grade.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    private Instructor instructor(Connection connection, int userId) throws ServiceException {
        return instructorDao.findByUserId(connection, userId)
                .orElseThrow(() -> new ServiceException("Instructor not found.", "NOT_FOUND"));
    }

    private static String validateGrade(String grade) throws ServiceException {
        if (grade == null || grade.isBlank()) {
            throw invalidGrade();
        }
        String trimmed = grade.trim();
        if (LETTER_GRADE.matcher(trimmed).matches()) {
            return trimmed;
        }
        try {
            double parsed = Double.parseDouble(trimmed);
            if (Double.isNaN(parsed) || parsed < 0 || parsed > 100) {
                throw invalidGrade();
            }
            return trimmed;
        } catch (NumberFormatException e) {
            throw invalidGrade();
        }
    }

    private static ServiceException invalidGrade() {
        return new ServiceException(
                "Use a letter grade (A-F, A+ ...) or a number from 0 to 100.", "INVALID_GRADE");
    }

    private static void rollback(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // The original failure is more useful; the connection is closed by try-with-resources.
        }
    }
}
