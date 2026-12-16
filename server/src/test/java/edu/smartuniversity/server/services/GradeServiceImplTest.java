package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Grade;
import edu.smartuniversity.shared.models.GradeRecord;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradeServiceImplTest {

    private static final int STUDENT_USER = 5;
    private static final int STUDENT_ID = 11;
    private static final int INSTRUCTOR_USER = 7;
    private static final int INSTRUCTOR_ID = 3;
    private static final int OTHER_INSTRUCTOR_USER = 8;
    private static final int OTHER_INSTRUCTOR_ID = 4;
    private static final int COURSE_ID = 1;
    private static final int OTHER_COURSE_ID = 2;

    private FakeStudentDao studentDao;
    private FakeCourseDao courseDao;
    private FakeEnrollmentDao enrollmentDao;
    private FakeGradeDao gradeDao;
    private FakeInstructorDao instructorDao;
    private RecordingConnection connection;
    private GradeServiceImpl service;

    @BeforeEach
    void setUp() {
        studentDao = new FakeStudentDao()
                .add(new Student(STUDENT_ID, STUDENT_USER, "CS", 2))
                .add(new Student(12, 6, "IS", 3));
        courseDao = new FakeCourseDao()
                .add(new Course(COURSE_ID, "Data Structures", "Lists", 30, INSTRUCTOR_ID,
                        "Mon 10:00"))
                .add(new Course(OTHER_COURSE_ID, "Linear Algebra", null, 20,
                        OTHER_INSTRUCTOR_ID, "Tue 12:00"));
        enrollmentDao = new FakeEnrollmentDao()
                .add(new Enrollment(100, STUDENT_ID, COURSE_ID, LocalDate.now(),
                        EnrollmentStatus.ENROLLED))
                .add(new Enrollment(101, STUDENT_ID, OTHER_COURSE_ID, LocalDate.now(),
                        EnrollmentStatus.ENROLLED))
                .add(new Enrollment(103, 12, COURSE_ID, LocalDate.now(),
                        EnrollmentStatus.ENROLLED));
        gradeDao = new FakeGradeDao()
                .add(new Grade(1, 100, "A", "Excellent"));
        instructorDao = new FakeInstructorDao()
                .add(new Instructor(INSTRUCTOR_ID, INSTRUCTOR_USER, "CS"))
                .add(new Instructor(OTHER_INSTRUCTOR_ID, OTHER_INSTRUCTOR_USER, "Math"));
        connection = new RecordingConnection();
        service = new GradeServiceImpl(studentDao, courseDao, enrollmentDao, gradeDao,
                instructorDao, connection::connection);
    }

    @Test
    void viewGradesReturnsEveryEnrollmentWithItsGrade() throws Exception {
        List<GradeRecord> records = service.listStudentGrades(STUDENT_USER);

        assertEquals(2, records.size());
        GradeRecord graded = find(records, 100);
        assertEquals(COURSE_ID, graded.courseId());
        assertEquals("Data Structures", graded.courseName());
        assertEquals("A", graded.grade());
        assertEquals("Excellent", graded.remarks());

        GradeRecord notGraded = find(records, 101);
        assertNull(notGraded.grade());
        assertNull(notGraded.remarks());
    }

    @Test
    void viewGradesSkipsDroppedEnrollments() throws Exception {
        enrollmentDao.add(new Enrollment(104, STUDENT_ID, OTHER_COURSE_ID, LocalDate.now(),
                EnrollmentStatus.DROPPED));
        gradeDao.add(new Grade(2, 104, "B", "Dropped"));

        List<GradeRecord> records = service.listStudentGrades(STUDENT_USER);

        assertEquals(2, records.size());
        assertFalse(records.stream().anyMatch(record -> record.enrollmentId() == 104));
        assertEquals(1, records.stream().filter(record -> record.enrollmentId() == 100).count());
    }

    @Test
    void viewGradesForAnUnknownStudentIsNotFound() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.listStudentGrades(404));

        assertEquals("NOT_FOUND", error.errorCode());
    }

    @Test
    void saveGradeInsertsWhenNoGradeExists() throws Exception {
        Grade saved = service.saveGrade(INSTRUCTOR_USER, 103, "B+", "Good");

        assertTrue(saved.gradeId() > 0);
        assertEquals(103, saved.enrollmentId());
        assertEquals("B+", saved.grade());
        assertEquals("Good", saved.remarks());
        assertEquals(2, gradeDao.all().size());
        assertTrue(connection.committed());
        assertFalse(connection.rolledBack());
        assertTrue(connection.closed());
    }

    @Test
    void saveGradeUpdatesTheExistingRowInsteadOfDuplicatingIt() throws Exception {
        Grade saved = service.saveGrade(INSTRUCTOR_USER, 100, "A-", "Revised");

        assertEquals(1, saved.gradeId());
        assertEquals(1, gradeDao.all().size());
        assertEquals("A-", gradeDao.findByEnrollment(null, 100).orElseThrow().grade());
        assertEquals("Revised", gradeDao.findByEnrollment(null, 100).orElseThrow().remarks());
        assertTrue(connection.committed());
    }

    @Test
    void gradingAnotherInstructorsCourseIsForbidden() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.saveGrade(INSTRUCTOR_USER, 101, "A", null));

        assertEquals("FORBIDDEN", error.errorCode());
        assertTrue(connection.rolledBack());
        assertEquals(1, gradeDao.all().size());
    }

    @Test
    void gradingADroppedEnrollmentIsRejected() {
        enrollmentDao.add(new Enrollment(102, 12, COURSE_ID, LocalDate.now(),
                EnrollmentStatus.DROPPED));

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.saveGrade(INSTRUCTOR_USER, 102, "A", null));

        assertEquals("NOT_REGISTERED", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void unknownEnrollmentIsNotFound() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.saveGrade(INSTRUCTOR_USER, 999, "A", null));

        assertEquals("NOT_FOUND", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void unknownInstructorIsNotFound() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.saveGrade(404, 100, "A", null));

        assertEquals("NOT_FOUND", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void invalidGradesAreRejected() {
        for (String grade : List.of("", "   ", "Z", "A*", "101", "-1", "excellent")) {
            RecordingConnection invalidConnection = new RecordingConnection();
            GradeServiceImpl invalidService = new GradeServiceImpl(
                    studentDao, courseDao, enrollmentDao, gradeDao, instructorDao,
                    invalidConnection::connection);

            ServiceException error = assertThrows(ServiceException.class,
                    () -> invalidService.saveGrade(INSTRUCTOR_USER, 103, grade, null));

            assertEquals("INVALID_GRADE", error.errorCode(), "grade: " + grade);
            assertTrue(invalidConnection.rolledBack(), "grade: " + grade);
        }
    }

    @Test
    void letterGradesAreCaseInsensitiveAndDecimalsAreAllowed() throws Exception {
        assertEquals("f", service.saveGrade(INSTRUCTOR_USER, 103, "f", null).grade());
        assertEquals("92.5", service.saveGrade(INSTRUCTOR_USER, 103, "92.5", null).grade());
    }

    @Test
    void aFailingInsertRollsBackAndPropagates() {
        gradeDao.failingInsert();

        assertThrows(RuntimeException.class,
                () -> service.saveGrade(INSTRUCTOR_USER, 103, "A", null));

        assertTrue(connection.rolledBack());
        assertFalse(connection.committed());
    }

    private static GradeRecord find(List<GradeRecord> records, int enrollmentId) {
        return records.stream()
                .filter(record -> record.enrollmentId() == enrollmentId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("record " + enrollmentId + " missing"));
    }
}
