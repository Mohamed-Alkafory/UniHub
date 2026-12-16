package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.EnrolledStudent;
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Grade;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InstructorServiceImplTest {

    private static final int INSTRUCTOR_USER = 7;
    private static final int INSTRUCTOR_ID = 3;
    private static final int OTHER_INSTRUCTOR_ID = 4;
    private static final int COURSE_ID = 1;

    private RecordingConnection connection;
    private InstructorServiceImpl service;

    @BeforeEach
    void setUp() {
        FakeStudentDao studentDao = new FakeStudentDao()
                .add(new Student(11, 5, "CS", 2))
                .add(new Student(12, 6, "IS", 3))
                .add(new Student(13, 9, "CS", 1));
        FakeUserDao userDao = new FakeUserDao()
                .add(new User(5, "sara", "hash", "Sara Ali", "sara@uni.edu", Role.STUDENT))
                .add(new User(6, "omar", "hash", "Omar Hassan", "omar@uni.edu", Role.STUDENT))
                .add(new User(9, "dina", "hash", "Dina Adel", "dina@uni.edu", Role.STUDENT))
                .add(new User(INSTRUCTOR_USER, "mona", "hash", "Dr. Mona", "mona@uni.edu",
                        Role.INSTRUCTOR))
                .add(new User(8, "ali", "hash", "Dr. Ali", "ali@uni.edu", Role.INSTRUCTOR));
        FakeInstructorDao instructorDao = new FakeInstructorDao()
                .add(new Instructor(INSTRUCTOR_ID, INSTRUCTOR_USER, "CS"))
                .add(new Instructor(OTHER_INSTRUCTOR_ID, 8, "Math"));
        FakeCourseDao courseDao = new FakeCourseDao()
                .add(new Course(COURSE_ID, "Data Structures", "Lists", 30, INSTRUCTOR_ID,
                        "Mon 10:00"))
                .add(new Course(2, "Linear Algebra", null, 20, OTHER_INSTRUCTOR_ID,
                        "Tue 12:00"))
                .add(new Course(3, "Databases", null, 25, INSTRUCTOR_ID, "Wed 09:00"))
                .enrolled(COURSE_ID, 2)
                .enrolled(2, 1)
                .enrolled(3, 0);
        FakeEnrollmentDao enrollmentDao = new FakeEnrollmentDao()
                .add(new Enrollment(100, 11, COURSE_ID, LocalDate.now(),
                        EnrollmentStatus.ENROLLED))
                .add(new Enrollment(101, 12, COURSE_ID, LocalDate.now(),
                        EnrollmentStatus.ENROLLED))
                .add(new Enrollment(102, 13, COURSE_ID, LocalDate.now(),
                        EnrollmentStatus.DROPPED))
                .add(new Enrollment(103, 11, 2, LocalDate.now(), EnrollmentStatus.ENROLLED));
        FakeGradeDao gradeDao = new FakeGradeDao()
                .add(new Grade(1, 100, "A", "Excellent"));
        CourseService courseService =
                new CourseServiceImpl(courseDao, instructorDao, userDao, () -> null);

        connection = new RecordingConnection();
        service = new InstructorServiceImpl(instructorDao, courseDao, studentDao, userDao,
                enrollmentDao, gradeDao, courseService, connection::connection);
    }

    @Test
    void assignedCoursesContainOnlyThisInstructorsCourses() throws Exception {
        List<CourseDetails> courses = service.listAssignedCourses(INSTRUCTOR_USER);

        assertEquals(2, courses.size());
        assertEquals(List.of(1, 3), courses.stream().map(CourseDetails::courseId).toList());
        assertEquals("Dr. Mona", courses.get(0).instructorName());
    }

    @Test
    void assignedCoursesForAnUnknownInstructorIsNotFound() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.listAssignedCourses(404));

        assertEquals("NOT_FOUND", error.errorCode());
    }

    @Test
    void classListContainsOnlyEnrolledStudentsWithGrades() throws Exception {
        List<EnrolledStudent> students = service.listClassList(INSTRUCTOR_USER, COURSE_ID);

        assertEquals(2, students.size());
        EnrolledStudent sara = find(students, 11);
        assertEquals("Sara Ali", sara.fullName());
        assertEquals("CS", sara.department());
        assertEquals(2, sara.academicYear());
        assertEquals(100, sara.enrollmentId());
        assertEquals(EnrollmentStatus.ENROLLED, sara.status());
        assertEquals("A", sara.grade());
        assertEquals("Excellent", sara.remarks());
    }

    @Test
    void classListOfAnotherInstructorsCourseIsForbidden() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.listClassList(INSTRUCTOR_USER, 2));

        assertEquals("FORBIDDEN", error.errorCode());
    }

    @Test
    void classListOfAnUnknownCourseIsNotFound() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.listClassList(INSTRUCTOR_USER, 99));

        assertEquals("NOT_FOUND", error.errorCode());
    }

    @Test
    void courseEnrollmentReturnsDetailsAndTheClassList() throws Exception {
        InstructorService.CourseEnrollment enrollment =
                service.getCourseEnrollment(INSTRUCTOR_USER, COURSE_ID);

        assertEquals(COURSE_ID, enrollment.courseDetails().courseId());
        assertEquals("Dr. Mona", enrollment.courseDetails().instructorName());
        assertEquals(2, enrollment.enrolledStudents().size());
    }

    @Test
    void courseEnrollmentOfAnotherInstructorsCourseIsForbidden() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.getCourseEnrollment(INSTRUCTOR_USER, 2));

        assertEquals("FORBIDDEN", error.errorCode());
    }

    private static EnrolledStudent find(List<EnrolledStudent> students, int studentId) {
        return students.stream()
                .filter(student -> student.studentId() == studentId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("student " + studentId + " missing"));
    }
}
