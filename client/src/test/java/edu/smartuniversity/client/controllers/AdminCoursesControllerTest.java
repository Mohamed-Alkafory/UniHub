package edu.smartuniversity.client.controllers;

import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminCoursesControllerTest {

    @Test
    void mapsUserIdToInstructorIdAndSkipsUsersWithoutAProfile() {
        List<UserSummary> users = List.of(
                new UserSummary(2, "instructor1", "Dr. Sara Hassan",
                        "sara@university.edu", Role.INSTRUCTOR),
                new UserSummary(7, "instructor2", "Dr. No Profile",
                        "noprofile@university.edu", Role.INSTRUCTOR));
        List<Instructor> profiles = List.of(
                new Instructor(1, 2, "Computer Science"));

        List<AdminCoursesController.InstructorOption> options =
                AdminCoursesController.instructorOptions(users, profiles);

        assertEquals(2, options.size());
        assertNull(options.get(0).id());
        assertEquals(1, options.get(1).id());
        assertTrue(options.get(1).label().contains("Dr. Sara Hassan"));
        assertFalse(options.stream().anyMatch(option -> Integer.valueOf(7).equals(option.id())));
    }
}
