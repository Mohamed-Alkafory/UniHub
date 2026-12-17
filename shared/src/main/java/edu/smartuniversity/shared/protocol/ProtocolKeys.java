package edu.smartuniversity.shared.protocol;

/**
 * Canonical parameter names used by {@code Request} and {@code Response} payload maps.
 *
 * <p>Using constants instead of string literals keeps the client, server and tests in sync.</p>
 */
public final class ProtocolKeys {
    private ProtocolKeys() {
    }

    public static final String SESSION_TOKEN = "sessionToken";
    public static final String USERNAME = "username";
    public static final String PASSWORD = "password";
    public static final String USER_ID = "userId";
    public static final String STUDENT_ID = "studentId";
    public static final String INSTRUCTOR_ID = "instructorId";
    public static final String COURSE_ID = "courseId";
    public static final String ENROLLMENT_ID = "enrollmentId";
    public static final String FULL_NAME = "fullName";
    public static final String EMAIL = "email";
    public static final String ROLE = "role";
    public static final String DEPARTMENT = "department";
    public static final String ACADEMIC_YEAR = "academicYear";
    public static final String COURSE_NAME = "courseName";
    public static final String DESCRIPTION = "description";
    public static final String CAPACITY = "capacity";
    public static final String SCHEDULE = "schedule";
    public static final String GRADE = "grade";
    public static final String REMARKS = "remarks";
    public static final String STATUS = "status";
    public static final String SEARCH = "search";

    public static final String USER = "user";
    public static final String USER_SUMMARY = "userSummary";
    public static final String GRADE_RECORDS = "gradeRecords";
    public static final String STUDENT = "student";
    public static final String COURSE = "course";
    public static final String COURSES = "courses";
    public static final String COURSE_DETAILS = "courseDetails";
    public static final String USERS = "users";
    public static final String INSTRUCTORS = "instructors";
    public static final String ENROLLED_STUDENTS = "enrolledStudents";
    public static final String REGISTRATION_SUMMARIES = "registrationSummaries";

    // Optional advanced features (bonus)
    public static final String MESSAGES = "messages";
    public static final String NOTIFICATIONS = "notifications";
    public static final String CONTACTS = "contacts";
    public static final String AUDIT_ENTRIES = "auditEntries";
    public static final String REPORT = "report";
    public static final String OLD_PASSWORD = "oldPassword";
    public static final String NEW_PASSWORD = "newPassword";
    public static final String RECIPIENT_USER_ID = "recipientUserId";
    public static final String TEXT = "text";
}
