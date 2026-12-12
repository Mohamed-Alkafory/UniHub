package edu.smartuniversity.shared.protocol;

import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.EnrolledStudent;
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Grade;
import edu.smartuniversity.shared.models.GradeRecord;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.RegistrationSummary;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Single, documented binary codec for the whole system. Both the client and the server use it, so
 * the wire format can never drift between the two sides.
 *
 * <p><strong>Frame format</strong></p>
 * <pre>
 * request  := utf operation  map
 * response := bool success   utf message  map
 * map      := int size       (utf key  value)*
 * value    := byte typeTag   payload
 * </pre>
 *
 * Supported type tags: null, string, int, long, boolean, double, date (epoch day, long),
 * role, enrollment status, list, and the shared read/write models. See {@code docs/protocol.md}.
 *
 * <p>This class is stateless and thread-safe.</p>
 */
public final class Codec {

    private static final byte T_NULL = 0;
    private static final byte T_STRING = 1;
    private static final byte T_INT = 2;
    private static final byte T_LONG = 3;
    private static final byte T_BOOLEAN = 4;
    private static final byte T_DOUBLE = 5;
    private static final byte T_DATE = 6;
    private static final byte T_ROLE = 7;
    private static final byte T_ENROLLMENT_STATUS = 8;
    private static final byte T_LIST = 9;
    private static final byte T_USER = 10;
    private static final byte T_STUDENT = 11;
    private static final byte T_INSTRUCTOR = 12;
    private static final byte T_COURSE = 13;
    private static final byte T_ENROLLMENT = 14;
    private static final byte T_GRADE = 15;
    private static final byte T_COURSE_DETAILS = 16;
    private static final byte T_ENROLLED_STUDENT = 17;
    private static final byte T_REGISTRATION_SUMMARY = 18;
    private static final byte T_USER_SUMMARY = 19;
    private static final byte T_GRADE_RECORD = 20;

    private Codec() {
    }

    // ------------------------------------------------------------------ requests

    public static void writeRequest(DataOutput out, Request request) throws IOException {
        Objects.requireNonNull(out, "out");
        Objects.requireNonNull(request, "request");
        out.writeUTF(request.operation().name());
        writeMap(out, request.parameters());
    }

    public static Request readRequest(DataInput in) throws IOException {
        Objects.requireNonNull(in, "in");
        String operationName = in.readUTF();
        Operation operation;
        try {
            operation = Operation.valueOf(operationName);
        } catch (IllegalArgumentException e) {
            throw new IOException("Unknown operation: " + operationName, e);
        }
        return new Request(operation, readMap(in));
    }

    // ----------------------------------------------------------------- responses

    public static void writeResponse(DataOutput out, Response response) throws IOException {
        Objects.requireNonNull(out, "out");
        Objects.requireNonNull(response, "response");
        out.writeBoolean(response.success());
        out.writeUTF(response.message() == null ? "" : response.message());
        writeMap(out, response.data());
    }

    public static Response readResponse(DataInput in) throws IOException {
        Objects.requireNonNull(in, "in");
        boolean success = in.readBoolean();
        String message = in.readUTF();
        return new Response(success, message, readMap(in));
    }

    // ---------------------------------------------------------------------- maps

    private static void writeMap(DataOutput out, Map<String, Object> map) throws IOException {
        out.writeInt(map.size());
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            out.writeUTF(entry.getKey());
            writeValue(out, entry.getValue());
        }
    }

    private static Map<String, Object> readMap(DataInput in) throws IOException {
        int size = in.readInt();
        if (size < 0) {
            throw new IOException("Negative map size: " + size);
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            String key = in.readUTF();
            map.put(key, readValue(in));
        }
        return map;
    }

    // -------------------------------------------------------------------- values

    private static void writeValue(DataOutput out, Object value) throws IOException {
        if (value == null) {
            out.writeByte(T_NULL);
        } else if (value instanceof String s) {
            out.writeByte(T_STRING);
            out.writeUTF(s);
        } else if (value instanceof Integer i) {
            out.writeByte(T_INT);
            out.writeInt(i);
        } else if (value instanceof Long l) {
            out.writeByte(T_LONG);
            out.writeLong(l);
        } else if (value instanceof Boolean b) {
            out.writeByte(T_BOOLEAN);
            out.writeBoolean(b);
        } else if (value instanceof Double d) {
            out.writeByte(T_DOUBLE);
            out.writeDouble(d);
        } else if (value instanceof LocalDate date) {
            out.writeByte(T_DATE);
            out.writeLong(date.toEpochDay());
        } else if (value instanceof Role role) {
            out.writeByte(T_ROLE);
            out.writeUTF(role.name());
        } else if (value instanceof EnrollmentStatus status) {
            out.writeByte(T_ENROLLMENT_STATUS);
            out.writeUTF(status.name());
        } else if (value instanceof List<?> list) {
            out.writeByte(T_LIST);
            out.writeInt(list.size());
            for (Object element : list) {
                writeValue(out, element);
            }
        } else if (value instanceof User user) {
            out.writeByte(T_USER);
            out.writeInt(user.userId());
            out.writeUTF(user.username());
            out.writeUTF(user.passwordHash());
            out.writeUTF(user.fullName());
            out.writeUTF(user.email());
            out.writeUTF(user.role().name());
        } else if (value instanceof Student student) {
            out.writeByte(T_STUDENT);
            out.writeInt(student.studentId());
            out.writeInt(student.userId());
            out.writeUTF(student.department());
            out.writeInt(student.academicYear());
        } else if (value instanceof Instructor instructor) {
            out.writeByte(T_INSTRUCTOR);
            out.writeInt(instructor.instructorId());
            out.writeInt(instructor.userId());
            out.writeUTF(instructor.department());
        } else if (value instanceof Course course) {
            out.writeByte(T_COURSE);
            out.writeInt(course.courseId());
            out.writeUTF(course.courseName());
            out.writeUTF(course.description() == null ? "" : course.description());
            out.writeInt(course.capacity());
            writeValue(out, course.instructorId());
            out.writeUTF(course.schedule() == null ? "" : course.schedule());
        } else if (value instanceof Enrollment enrollment) {
            out.writeByte(T_ENROLLMENT);
            out.writeInt(enrollment.enrollmentId());
            out.writeInt(enrollment.studentId());
            out.writeInt(enrollment.courseId());
            writeValue(out, enrollment.enrollmentDate());
            out.writeUTF(enrollment.status().name());
        } else if (value instanceof Grade grade) {
            out.writeByte(T_GRADE);
            out.writeInt(grade.gradeId());
            out.writeInt(grade.enrollmentId());
            writeValue(out, grade.grade());
            writeValue(out, grade.remarks());
        } else if (value instanceof CourseDetails details) {
            out.writeByte(T_COURSE_DETAILS);
            out.writeInt(details.courseId());
            out.writeUTF(details.courseName());
            writeValue(out, details.description());
            out.writeInt(details.capacity());
            writeValue(out, details.instructorId());
            writeValue(out, details.instructorName());
            writeValue(out, details.schedule());
            out.writeInt(details.enrolledCount());
            out.writeInt(details.availableSeats());
        } else if (value instanceof EnrolledStudent student) {
            out.writeByte(T_ENROLLED_STUDENT);
            out.writeInt(student.studentId());
            out.writeUTF(student.fullName());
            writeValue(out, student.department());
            out.writeInt(student.academicYear());
            out.writeInt(student.enrollmentId());
            out.writeUTF(student.status().name());
            writeValue(out, student.grade());
            writeValue(out, student.remarks());
        } else if (value instanceof RegistrationSummary summary) {
            out.writeByte(T_REGISTRATION_SUMMARY);
            out.writeInt(summary.courseId());
            out.writeUTF(summary.courseName());
            writeValue(out, summary.instructorName());
            out.writeInt(summary.capacity());
            out.writeInt(summary.enrolledCount());
            out.writeInt(summary.availableSeats());
        } else if (value instanceof UserSummary userSummary) {
            out.writeByte(T_USER_SUMMARY);
            out.writeInt(userSummary.userId());
            out.writeUTF(userSummary.username());
            out.writeUTF(userSummary.fullName());
            out.writeUTF(userSummary.email());
            out.writeUTF(userSummary.role().name());
        } else if (value instanceof GradeRecord gradeRecord) {
            out.writeByte(T_GRADE_RECORD);
            out.writeInt(gradeRecord.enrollmentId());
            out.writeInt(gradeRecord.courseId());
            out.writeUTF(gradeRecord.courseName());
            writeValue(out, gradeRecord.grade());
            writeValue(out, gradeRecord.remarks());
        } else {
            throw new IOException("Unsupported protocol value type: " + value.getClass().getName());
        }
    }

    private static Object readValue(DataInput in) throws IOException {
        byte tag = in.readByte();
        return switch (tag) {
            case T_NULL -> null;
            case T_STRING -> in.readUTF();
            case T_INT -> in.readInt();
            case T_LONG -> in.readLong();
            case T_BOOLEAN -> in.readBoolean();
            case T_DOUBLE -> in.readDouble();
            case T_DATE -> LocalDate.ofEpochDay(in.readLong());
            case T_ROLE -> Role.valueOf(in.readUTF());
            case T_ENROLLMENT_STATUS -> EnrollmentStatus.valueOf(in.readUTF());
            case T_LIST -> readList(in);
            case T_USER -> new User(in.readInt(), in.readUTF(), in.readUTF(), in.readUTF(),
                    in.readUTF(), Role.valueOf(in.readUTF()));
            case T_STUDENT -> new Student(in.readInt(), in.readInt(), in.readUTF(), in.readInt());
            case T_INSTRUCTOR -> new Instructor(in.readInt(), in.readInt(), in.readUTF());
            case T_COURSE -> new Course(in.readInt(), in.readUTF(), emptyToNull(in.readUTF()),
                    in.readInt(), asInteger(readValue(in)), emptyToNull(in.readUTF()));
            case T_ENROLLMENT -> new Enrollment(in.readInt(), in.readInt(), in.readInt(),
                    asDate(readValue(in)), EnrollmentStatus.valueOf(in.readUTF()));
            case T_GRADE -> new Grade(in.readInt(), in.readInt(), asString(readValue(in)),
                    asString(readValue(in)));
            case T_COURSE_DETAILS -> new CourseDetails(in.readInt(), in.readUTF(),
                    asString(readValue(in)), in.readInt(), asInteger(readValue(in)),
                    asString(readValue(in)), asString(readValue(in)), in.readInt(), in.readInt());
            case T_ENROLLED_STUDENT -> new EnrolledStudent(in.readInt(), in.readUTF(),
                    asString(readValue(in)), in.readInt(), in.readInt(),
                    EnrollmentStatus.valueOf(in.readUTF()), asString(readValue(in)),
                    asString(readValue(in)));
            case T_REGISTRATION_SUMMARY -> new RegistrationSummary(in.readInt(), in.readUTF(),
                    asString(readValue(in)), in.readInt(), in.readInt(), in.readInt());
            case T_USER_SUMMARY -> new UserSummary(in.readInt(), in.readUTF(), in.readUTF(),
                    in.readUTF(), Role.valueOf(in.readUTF()));
            case T_GRADE_RECORD -> new GradeRecord(in.readInt(), in.readInt(), in.readUTF(),
                    asString(readValue(in)), asString(readValue(in)));
            default -> throw new IOException("Unknown protocol type tag: " + tag);
        };
    }

    private static List<Object> readList(DataInput in) throws IOException {
        int size = in.readInt();
        if (size < 0) {
            throw new IOException("Negative list size: " + size);
        }
        List<Object> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(readValue(in));
        }
        return list;
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private static String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private static Integer asInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.valueOf(value.toString());
    }

    private static LocalDate asDate(Object value) {
        return (LocalDate) value;
    }
}
