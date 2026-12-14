package edu.smartuniversity.client.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The input rules behind every form. They are plain Java, so they run in CI without a display.
 */
class ValidationTest {

    @Test
    void usernameAcceptsTheSeedAccounts() {
        assertNull(Validation.username("student1"));
        assertNull(Validation.username("instructor1"));
        assertNull(Validation.username("admin"));
    }

    @Test
    void usernameRejectsShortBlankAndIllegalCharacters() {
        assertNotNull(Validation.username(""));
        assertNotNull(Validation.username("  "));
        assertNotNull(Validation.username("ab"));
        assertNotNull(Validation.username("has space"));
        assertNotNull(Validation.username("semi;colon"));
    }

    @Test
    void passwordNeedsSixCharacters() {
        assertNull(Validation.password("Student@123"));
        assertNotNull(Validation.password("12345"));
        assertNotNull(Validation.password(""));
    }

    @Test
    void emailNeedsAnAtSignAndADot() {
        assertNull(Validation.email("s1@university.edu"));
        assertNotNull(Validation.email("s1@university"));
        assertNotNull(Validation.email("s1.university.edu"));
        assertNotNull(Validation.email(""));
    }

    @Test
    void capacityMustBeAWholeNumberAboveZero() {
        assertNull(Validation.positiveInt("30", "Capacity"));
        assertNotNull(Validation.positiveInt("0", "Capacity"));
        assertNotNull(Validation.positiveInt("-5", "Capacity"));
        assertNotNull(Validation.positiveInt("many", "Capacity"));
    }

    @Test
    void academicYearRunsFromOneToSix() {
        assertNull(Validation.academicYear("1"));
        assertNull(Validation.academicYear("6"));
        assertNotNull(Validation.academicYear("0"));
        assertNotNull(Validation.academicYear("7"));
    }

    @Test
    void gradeAcceptsLettersAndPercentages() {
        assertNull(Validation.grade("A"));
        assertNull(Validation.grade("B+"));
        assertNull(Validation.grade("f"));
        assertNull(Validation.grade("92"));
        assertNull(Validation.grade("100"));
        assertNotNull(Validation.grade(""));
        assertNotNull(Validation.grade("101"));
        assertNotNull(Validation.grade("A*"));
        assertNotNull(Validation.grade("excellent"));
    }
}
