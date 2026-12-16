package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CourseServiceImplTest {

    private CourseServiceImpl service;

    @BeforeEach
    void setUp() {
        FakeCourseDao courseDao = new FakeCourseDao()
                .add(new Course(1, "Data Structures", "Lists and trees", 30, 3, "Mon 10:00"))
                .add(new Course(2, "Linear Algebra", null, 5, null, "Tue 12:00"))
                .enrolled(1, 12)
                .enrolled(2, 8);
        FakeInstructorDao instructorDao = new FakeInstructorDao()
                .add(new Instructor(3, 77, "CS"));
        FakeUserDao userDao = new FakeUserDao()
                .add(new User(77, "mona", "hash", "Dr. Mona", "mona@uni.edu", Role.INSTRUCTOR));

        service = new CourseServiceImpl(courseDao, instructorDao, userDao, () -> null);
    }

    @Test
    void listsEveryCourseWithInstructorAndSeats() throws Exception {
        List<CourseDetails> courses = service.listCourses(null);

        assertEquals(2, courses.size());
        CourseDetails dataStructures = find(courses, 1);
        assertEquals("Data Structures", dataStructures.courseName());
        assertEquals("Dr. Mona", dataStructures.instructorName());
        assertEquals(12, dataStructures.enrolledCount());
        assertEquals(18, dataStructures.availableSeats());
    }

    @Test
    void searchMatchesTheCourseNameIgnoringCase() throws Exception {
        List<CourseDetails> courses = service.listCourses("LINEAR");

        assertEquals(1, courses.size());
        assertEquals("Linear Algebra", courses.get(0).courseName());
    }

    @Test
    void blankSearchReturnsEverything() throws Exception {
        assertEquals(2, service.listCourses("   ").size());
    }

    @Test
    void availableSeatsNeverGoBelowZero() throws Exception {
        CourseDetails linearAlgebra = find(service.listCourses(null), 2);

        assertEquals(8, linearAlgebra.enrolledCount());
        assertEquals(0, linearAlgebra.availableSeats());
        assertNull(linearAlgebra.instructorName());
    }

    @Test
    void getCourseDetailsReturnsOneCourse() throws Exception {
        CourseDetails details = service.getCourseDetails(1);

        assertEquals("Data Structures", details.courseName());
        assertEquals("Mon 10:00", details.schedule());
        assertEquals(30, details.capacity());
        assertEquals("Dr. Mona", details.instructorName());
    }

    @Test
    void unknownCourseIsNotFound() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.getCourseDetails(99));

        assertEquals("NOT_FOUND", error.errorCode());
    }

    private static CourseDetails find(List<CourseDetails> courses, int courseId) {
        return courses.stream()
                .filter(course -> course.courseId() == courseId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("course " + courseId + " missing"));
    }
}
