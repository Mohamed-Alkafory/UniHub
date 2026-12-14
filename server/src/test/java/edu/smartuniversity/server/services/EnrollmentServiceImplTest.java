package edu.smartuniversity.server.services;

import edu.smartuniversity.server.concurrency.CourseLockManager;
import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class EnrollmentServiceImplTest {

    private static final int USER_ID = 5;
    private static final int STUDENT_ID = 11;
    private static final int COURSE_ID = 1;

    private FakeStudentDao studentDao;
    private FakeCourseDao courseDao;
    private FakeEnrollmentDao enrollmentDao;
    private RecordingConnection connection;
    private EnrollmentServiceImpl service;

    @BeforeEach
    void setUp() {
        studentDao = new FakeStudentDao()
                .add(new Student(STUDENT_ID, USER_ID, "CS", 2))
                .add(new Student(12, 6, "CS", 2));
        courseDao = new FakeCourseDao()
                .add(new Course(COURSE_ID, "Data Structures", "Lists", 2, 3, "Mon 10:00"))
                .add(new Course(2, "Linear Algebra", null, 5, null, "Tue 12:00"));
        enrollmentDao = new FakeEnrollmentDao();
        courseDao.countingActive(enrollmentDao::activeCount);
        connection = new RecordingConnection();
        service = service(studentDao, courseDao, enrollmentDao, connection);
    }

    @Test
    void registerCourseInsertsAnActiveEnrollmentAndCommits() throws Exception {
        Enrollment enrollment = service.registerCourse(USER_ID, COURSE_ID);

        assertTrue(enrollment.enrollmentId() > 0);
        assertEquals(STUDENT_ID, enrollment.studentId());
        assertEquals(COURSE_ID, enrollment.courseId());
        assertEquals(EnrollmentStatus.ENROLLED, enrollment.status());
        assertEquals(1, enrollmentDao.activeCount(COURSE_ID));
        assertTrue(connection.committed());
        assertFalse(connection.rolledBack());
        assertTrue(connection.closed());
    }

    @Test
    void unknownCourseIsNotFoundAndRolledBack() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.registerCourse(USER_ID, 99));

        assertEquals("NOT_FOUND", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void unknownStudentIsNotFoundAndRolledBack() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.registerCourse(404, COURSE_ID));

        assertEquals("NOT_FOUND", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void anActiveEnrollmentIsAlreadyRegistered() {
        enrollmentDao.add(new Enrollment(40, STUDENT_ID, COURSE_ID, LocalDate.now(),
                EnrollmentStatus.ENROLLED));

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.registerCourse(USER_ID, COURSE_ID));

        assertEquals("ALREADY_REGISTERED", error.errorCode());
        assertEquals(1, enrollmentDao.activeCount(COURSE_ID));
        assertTrue(connection.rolledBack());
    }

    @Test
    void aFullCourseIsRejected() {
        enrollmentDao
                .add(new Enrollment(41, 12, COURSE_ID, LocalDate.now(), EnrollmentStatus.ENROLLED))
                .add(new Enrollment(42, 13, COURSE_ID, LocalDate.now(), EnrollmentStatus.ENROLLED));

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.registerCourse(USER_ID, COURSE_ID));

        assertEquals("COURSE_FULL", error.errorCode());
        assertEquals(2, enrollmentDao.activeCount(COURSE_ID));
        assertTrue(connection.rolledBack());
    }

    @Test
    void registeringAgainAfterADropReactivatesTheSameRow() throws Exception {
        enrollmentDao.add(new Enrollment(50, STUDENT_ID, COURSE_ID, LocalDate.of(2026, 9, 1),
                EnrollmentStatus.DROPPED));

        Enrollment enrollment = service.registerCourse(USER_ID, COURSE_ID);

        assertEquals(50, enrollment.enrollmentId());
        assertEquals(EnrollmentStatus.ENROLLED, enrollment.status());
        assertEquals(1, enrollmentDao.all().size());
        assertEquals(1, enrollmentDao.activeCount(COURSE_ID));
        assertTrue(connection.committed());
    }

    @Test
    void aCompletedEnrollmentIsAlreadyRegistered() {
        enrollmentDao.add(new Enrollment(60, STUDENT_ID, COURSE_ID, LocalDate.now(),
                EnrollmentStatus.COMPLETED));

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.registerCourse(USER_ID, COURSE_ID));

        assertEquals("ALREADY_REGISTERED", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void dropCourseMarksTheEnrollmentAsDroppedAndCommits() throws Exception {
        enrollmentDao.add(new Enrollment(70, STUDENT_ID, COURSE_ID, LocalDate.now(),
                EnrollmentStatus.ENROLLED));

        service.dropCourse(USER_ID, COURSE_ID);

        assertEquals(0, enrollmentDao.activeCount(COURSE_ID));
        assertEquals(EnrollmentStatus.DROPPED,
                enrollmentDao.findByStudent(null, STUDENT_ID).get(0).status());
        assertTrue(connection.committed());
        assertTrue(connection.closed());
    }

    @Test
    void droppingWithoutAnActiveEnrollmentIsNotRegistered() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.dropCourse(USER_ID, COURSE_ID));

        assertEquals("NOT_REGISTERED", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void droppingForAnUnknownStudentIsNotRegistered() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.dropCourse(404, COURSE_ID));

        assertEquals("NOT_REGISTERED", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void myCoursesContainsOnlyActiveEnrollments() throws Exception {
        enrollmentDao
                .add(new Enrollment(80, STUDENT_ID, COURSE_ID, LocalDate.now(),
                        EnrollmentStatus.ENROLLED))
                .add(new Enrollment(81, STUDENT_ID, 2, LocalDate.now(),
                        EnrollmentStatus.DROPPED));

        List<CourseDetails> courses = service.listRegisteredCourses(USER_ID);

        assertEquals(1, courses.size());
        assertEquals(COURSE_ID, courses.get(0).courseId());
    }

    @Test
    void myCoursesForAnUnknownStudentIsNotFound() {
        EnrollmentServiceImpl withoutStudent = service(
                studentDao, courseDao, enrollmentDao, new RecordingConnection());

        ServiceException error = assertThrows(ServiceException.class,
                () -> withoutStudent.listRegisteredCourses(404));

        assertEquals("NOT_FOUND", error.errorCode());
    }

    @Test
    void aFailingInsertRollsBackAndPropagates() {
        enrollmentDao.failingInserts();

        assertThrows(RuntimeException.class, () -> service.registerCourse(USER_ID, COURSE_ID));

        assertTrue(connection.rolledBack());
        assertFalse(connection.committed());
    }

    @Test
    void connectionFailureIsReportedSafely() {
        EnrollmentServiceImpl failing = new EnrollmentServiceImpl(
                studentDao, courseDao, enrollmentDao, courseService(courseDao),
                new CourseLockManager(), () -> {
                    throw new SQLException("Communications link failure: localhost:3306");
                });

        ServiceException error = assertThrows(ServiceException.class,
                () -> failing.registerCourse(USER_ID, COURSE_ID));

        assertEquals("INTERNAL_ERROR", error.errorCode());
        assertFalse(error.getMessage().contains("3306"));
    }

    @Test
    void manyThreadsRacingForTheLastSeatYieldExactlyOneWinner() throws Exception {
        int rounds = 200;
        int students = 20;
        int courseId = 1;

        FakeStudentDao studentsDao = new FakeStudentDao();
        for (int i = 1; i <= students; i++) {
            studentsDao.add(new Student(100 + i, i, "CS", 1));
        }
        FakeEnrollmentDao enrollments = new FakeEnrollmentDao();
        FakeCourseDao courses = new FakeCourseDao()
                .add(new Course(courseId, "Last Seat", null, 1, null, "Mon 08:00"))
                .countingActive(enrollments::activeCount);
        EnrollmentServiceImpl racing = new EnrollmentServiceImpl(
                studentsDao, courses, enrollments, courseService(courses),
                new CourseLockManager(), () -> new RecordingConnection().connection());

        ExecutorService pool = Executors.newFixedThreadPool(students);
        try {
            for (int round = 0; round < rounds; round++) {
                enrollments.clear();
                CountDownLatch start = new CountDownLatch(1);
                List<Future<String>> results = new ArrayList<>();
                for (int i = 1; i <= students; i++) {
                    int userId = i;
                    results.add(pool.submit(() -> {
                        start.await();
                        try {
                            racing.registerCourse(userId, courseId);
                            return "OK";
                        } catch (ServiceException e) {
                            return e.errorCode();
                        } catch (RuntimeException e) {
                            return "RUNTIME:" + e.getMessage();
                        }
                    }));
                }
                start.countDown();

                int winners = 0;
                int full = 0;
                for (Future<String> result : results) {
                    String outcome = result.get(15, TimeUnit.SECONDS);
                    if ("OK".equals(outcome)) {
                        winners++;
                    } else if ("COURSE_FULL".equals(outcome)) {
                        full++;
                    } else {
                        fail("round " + round + " returned " + outcome);
                    }
                }

                assertEquals(1, winners, "round " + round + " must have one winner");
                assertEquals(students - 1, full, "round " + round + " losers see COURSE_FULL");
                assertEquals(1, enrollments.activeCount(courseId),
                        "round " + round + " must have one active enrollment");
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static EnrollmentServiceImpl service(FakeStudentDao students, FakeCourseDao courses,
                                                 FakeEnrollmentDao enrollments,
                                                 RecordingConnection connection) {
        return new EnrollmentServiceImpl(students, courses, enrollments,
                courseService(courses), new CourseLockManager(),
                connection::connection);
    }

    private static CourseServiceImpl courseService(FakeCourseDao courses) {
        return new CourseServiceImpl(courses, new FakeInstructorDao(),
                new FakeUserDao(), () -> null);
    }
}
