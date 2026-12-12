# Smart University Management System — Requirements

> **Source of truth.** This document defines the project scope. Do not add features that are not
> listed here. Section 10 (optional advanced features) is explicitly **out of scope** for the
> initial deliverable.

## 1. Project overview

Develop a Smart University Management System using Java. Students, instructors and administrators
interact through a graphical user interface. A Java client communicates with a separate Java server
over a network, while the server stores and retrieves information from a relational database. The
project integrates GUI, database programming, networking and multithreading.

## 2. Learning objectives

- Design a user-friendly JavaFX interface.
- Connect a Java application to a relational database using JDBC.
- Build a client-server application using TCP sockets.
- Exchange structured data between clients and the server.
- Handle multiple client connections concurrently.
- Apply validation, exception handling and synchronization.
- Integrate separate modules into one working application.

## 3. System architecture

A three-layer client-server architecture:

- **Client application** — JavaFX screens for students, instructors and administrators.
- **Application server** — receives requests, applies business rules and talks to the database.
- **Database** — MySQL 8 (relational).

**Important:** the JavaFX client communicates with the server only through sockets. The client must
not connect directly to the database. All database operations are performed by the server.

## 4. Main roles and features

### 4.1 Student

- Log in and log out.
- View and update permitted profile information.
- Browse available courses and course details.
- Register for or drop a course.
- View registered courses, grades and academic results.

### 4.2 Instructor

- View assigned courses and enrolled students.
- View class lists.
- Enter or update student grades.
- View course enrollment information.

### 4.3 Administrator

- Create, edit and delete student and instructor accounts.
- Create, update and remove courses.
- Assign instructors to courses.
- Set course capacity and manage course information.
- View registration summaries and reports.

## 5. GUI requirements (JavaFX)

Required screens:

- Login screen with input validation and role-based access.
- Dashboard customized for each user role.
- Course list with search or filtering.
- Course details showing instructor, schedule and available seats.
- Course registration screen with confirmation and error messages.
- Student profile and academic results screens.
- Instructor grade-entry screen.
- Administrator screens for managing users and courses.

Suggested JavaFX components: `Stage`, `Scene`, layout panes, `TableView`, `TextField`,
`PasswordField`, `Button`, `ComboBox`, `Alert` and event handlers.

## 6. Database requirements

Use JDBC on the server side. The database contains at least these tables:

| Table | Suggested fields | Purpose |
| --- | --- | --- |
| `Users` | `user_id`, `username`, `password_hash`, `full_name`, `email`, `role` | Login details and roles |
| `Students` | `student_id`, `user_id`, `department`, `academic_year` | Student-specific information |
| `Instructors` | `instructor_id`, `user_id`, `department` | Instructor-specific information |
| `Courses` | `course_id`, `course_name`, `description`, `capacity`, `instructor_id` | Course details and capacity |
| `Enrollments` | `enrollment_id`, `student_id`, `course_id`, `enrollment_date`, `status` | Student-course registrations |
| `Grades` | `grade_id`, `enrollment_id`, `grade`, `remarks` | Student results |

- Define primary keys and foreign keys.
- Use suitable data types and constraints.
- Prevent duplicate registration in the same course.
- Validate course capacity before confirming registration.
- Use `PreparedStatement` to reduce SQL injection risks.
- Use transactions when multiple database operations must succeed or fail together.

The course details screen also needs a **schedule** column on `Courses`.

## 7. Networking requirements

Implement communication between the JavaFX client and the Java server using TCP sockets.

- Use `ServerSocket` on the server to listen for incoming connections.
- Use `Socket` on the client to connect to the server.
- Use `DataInputStream` and `DataOutputStream` (or another documented protocol) to exchange
  requests and responses.
- Define a message format that identifies each operation and its required data.
- Return clear success or failure responses.
- Handle connection errors, invalid requests and unexpected client disconnections.

Example request operations: `LOGIN`, `GET_COURSES`, `REGISTER_COURSE`, `DROP_COURSE`,
`VIEW_GRADES`, `ADD_COURSE`, `UPDATE_GRADE`.

## 8. Multithreading and synchronization

- Serve multiple clients simultaneously.
- Handle each client connection in a separate thread or an `ExecutorService` thread pool.
- Do not block the JavaFX application thread while waiting for network responses.
- Protect shared resources and critical operations.
- Ensure two students cannot both register for the final available seat.
- Use synchronized methods/blocks, locks or database transactions where appropriate.

## 9. Example use case: student course registration

1. The student logs in through the JavaFX client.
2. The client sends a `LOGIN` request to the server through a socket.
3. The server validates the credentials using JDBC.
4. The student requests the available course list.
5. The student selects a course and clicks **Register**.
6. The server checks for duplicate registration and available seats.
7. If all checks pass, the server inserts the enrollment record.
8. The server returns a response and the client updates the screen.

## 10. Optional advanced features (out of scope)

The following are **bonus** items and are intentionally not part of this deliverable:

- In-app chat between students and instructors.
- Notifications when grades are published or course details change.
- Search and filtering by course, department or instructor.
- Exportable reports.
- Display of currently connected users.
- Password reset and improved authentication.
- Audit log of administrative actions.

> Note: the GUI requirement in section 5 already includes a course-list search/filter control; that
> control filters the list the client already holds and is **not** the advanced "search by
> department/instructor/reports" feature from this section.

## 11. Team organization

Suggested team size: 3–5 students.

- **GUI developer** — JavaFX screens, navigation, validation, user feedback.
- **Database developer** — schema design, SQL scripts, JDBC operations, data integrity.
- **Networking developer** — client-server communication, message protocol, connection handling.
- **Integration and testing developer** — module integration, concurrency tests, debugging,
  documentation.

For smaller teams responsibilities may be combined. Every member participates in integration and
the final demonstration.
