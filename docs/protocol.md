# Wire protocol

Both the JavaFX client and the server use a single codec: `shared/.../protocol/Codec`. This
document is the contract for that codec and for every operation.

## Ownership

- **Networking** owns this document, the framing/type tags, `Codec`, and connection/disconnect
  behaviour.
- **Server logic & integration** owns each operation's semantics: handler, service, session/role
  checks, and error mapping.
- **Database** owns the persistence details behind each operation (queries, constraints,
  transactions).
- **GUI** owns how each response is presented to the user.

## Transport

- TCP socket. Server default port **5000** (`SMART_UNI_PORT` or first CLI argument overrides it).
- One client connection is a sequence of **request → response** exchanges. A connection stays open
  until the client closes it or an error occurs.
- Strings are UTF-8, written with `DataOutput.writeUTF` (maximum 65,535 bytes each).

## Framing

```
request  := utf operation  map
response := bool success   utf message  map
map      := int size       (utf key  value)*
value    := byte typeTag   payload
```

`map` is used for both request `parameters` and response `data`.

### Value type tags

| Tag | Type | Payload |
| --- | --- | --- |
| 0 | null | — |
| 1 | String | UTF |
| 2 | int | 4 bytes |
| 3 | long | 8 bytes |
| 4 | boolean | 1 byte |
| 5 | double | 8 bytes |
| 6 | LocalDate | epoch day (long) |
| 7 | Role | enum name (UTF) |
| 8 | EnrollmentStatus | enum name (UTF) |
| 9 | list | int size, then values |
| 10 | User | fields in record order |
| 11 | Student | fields in record order |
| 12 | Instructor | fields in record order |
| 13 | Course | fields in record order |
| 14 | Enrollment | fields in record order |
| 15 | Grade | fields in record order |
| 16 | CourseDetails | fields in record order |
| 17 | EnrolledStudent | fields in record order |
| 18 | RegistrationSummary | fields in record order |
| 19 | UserSummary | fields in record order |
| 20 | GradeRecord | fields in record order |

Unknown tags or unsupported Java types cause an `IOException`; the server closes the connection.

## Envelope

`Response`:

- `success` — whether the operation completed.
- `message` — always safe to show to the user.
- `data` — operation result. Empty on failure, except for an optional `errorCode`.

Errors SHOULD include `data.errorCode`. Suggested codes:

`INVALID_REQUEST`, `INVALID_CREDENTIALS`, `NOT_AUTHENTICATED`, `FORBIDDEN`, `NOT_FOUND`,
`DUPLICATE`, `COURSE_FULL`, `ALREADY_REGISTERED`, `NOT_REGISTERED`, `INVALID_GRADE`,
`INTERNAL_ERROR`, `NOT_IMPLEMENTED`.

Operations without a registered handler answer with `success=false`,
`message="Not implemented: <OPERATION>"` and `data.errorCode="NOT_IMPLEMENTED"`.

## Sessions and roles

- `LOGIN` is the only operation that does not require a session.
- Every other request carries `sessionToken` (string) in `parameters`.
- The server resolves the caller's role from the session and rejects operations the role may not
  perform.
- Student and instructor operations derive the student/instructor identity from the session;
  client-supplied `studentId` / `instructorId` values are ignored.

## Operations

Notation: **R** = request parameter, **D** = response `data` key. Types:
`str`, `int`, `bool`, `date`, `list<T>`.

### Authentication

#### `LOGIN`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `username` | str | required |
| R | `password` | str | required, never logged |
| D | `sessionToken` | str | opaque token for later requests |
| D | `userSummary` | `UserSummary` | `userId, username, fullName, email, role` |

Errors: `INVALID_REQUEST` (missing field), `INVALID_CREDENTIALS`.

#### `LOGOUT`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `sessionToken` | str | required |

`D`: empty. Errors: none (unknown tokens are ignored).

### Student

#### `GET_PROFILE`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `studentId` | int | ignored; identity comes from session |
| D | `userSummary` | `UserSummary` | |
| D | `student` | `Student` | `studentId, userId, department, academicYear` |

Errors: `NOT_FOUND`.

#### `UPDATE_PROFILE`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `studentId` | int | ignored; identity comes from session |
| R | `fullName` | str | permitted profile field |
| R | `email` | str | permitted profile field, unique |
| R | `department` | str | student-editable |
| R | `academicYear` | int | student-editable |
| D | `userSummary` | `UserSummary` | updated |
| D | `student` | `Student` | updated |

Errors: `INVALID_REQUEST`, `DUPLICATE` (email in use), `NOT_FOUND`.

#### `GET_COURSES`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `search` | str | optional; filters by course name on the server |
| D | `courses` | `list<CourseDetails>` | `courseId, courseName, description, capacity, instructorId, instructorName, schedule, enrolledCount, availableSeats` |

Errors: none.

#### `GET_COURSE_DETAILS`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `courseId` | int | required |
| D | `courseDetails` | `CourseDetails` | includes instructor, schedule, seats |

Errors: `NOT_FOUND`.

#### `REGISTER_COURSE`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `studentId` | int | ignored; identity comes from session |
| R | `courseId` | int | required |
| D | `enrollmentId` | int | the new enrollment |
| D | `status` | `EnrollmentStatus` | `ENROLLED` |

Errors: `ALREADY_REGISTERED`, `COURSE_FULL`, `NOT_FOUND`.

#### `DROP_COURSE`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `studentId` | int | ignored; identity comes from session |
| R | `courseId` | int | required |

`D`: empty (the enrollment status becomes `DROPPED`). Errors: `NOT_REGISTERED`.

#### `GET_MY_COURSES`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `studentId` | int | ignored; identity comes from session |
| D | `courses` | `list<CourseDetails>` | active registrations only |

Errors: `NOT_FOUND`.

#### `VIEW_GRADES`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `studentId` | int | ignored; identity comes from session |
| D | `gradeRecords` | `list<GradeRecord>` | `enrollmentId, courseId, courseName, grade, remarks` |

Errors: `NOT_FOUND`.

### Instructor

#### `GET_ASSIGNED_COURSES`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `instructorId` | int | ignored; identity comes from session |
| D | `courses` | `list<CourseDetails>` | |

Errors: `NOT_FOUND`.

#### `GET_CLASS_LIST`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `instructorId` | int | ignored; identity comes from session |
| R | `courseId` | int | required |
| D | `enrolledStudents` | `list<EnrolledStudent>` | `studentId, fullName, department, academicYear, enrollmentId, status, grade, remarks` |

Errors: `NOT_FOUND`, `FORBIDDEN` (course not assigned to this instructor).

#### `GET_COURSE_ENROLLMENT`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `instructorId` | int | ignored; identity comes from session |
| R | `courseId` | int | required |
| D | `courseDetails` | `CourseDetails` | |
| D | `enrolledStudents` | `list<EnrolledStudent>` | |

Errors: `NOT_FOUND`, `FORBIDDEN`.

#### `UPDATE_GRADE`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `instructorId` | int | ignored; identity comes from session |
| R | `enrollmentId` | int | required |
| R | `grade` | str | required, e.g. `A`, `B+`, `92` |
| R | `remarks` | str | optional |
| D | `grade` | `Grade` | `gradeId, enrollmentId, grade, remarks` |

Errors: `NOT_FOUND`, `FORBIDDEN`, `INVALID_GRADE`.

### Administrator

#### `GET_USERS`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `role` | `Role` | optional filter |
| D | `users` | `list<UserSummary>` | never includes password hashes |
| D | `instructors` | `list<Instructor>` | `instructorId, userId, department`; all instructor profiles when `role` is omitted or `INSTRUCTOR`, otherwise empty |

Errors: `FORBIDDEN`.

#### `CREATE_USER`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `username` | str | unique |
| R | `password` | str | plain, hashed by the server |
| R | `fullName` | str | |
| R | `email` | str | unique |
| R | `role` | `Role` | `STUDENT` or `INSTRUCTOR`; `ADMIN` is rejected |
| R | `department` | str | required for students/instructors |
| R | `academicYear` | int | required for students |
| D | `userSummary` | `UserSummary` | created account |

Errors: `INVALID_REQUEST` (including when `role` is `ADMIN`), `DUPLICATE`.

#### `UPDATE_USER`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `userId` | int | required |
| R | `fullName` | str | |
| R | `email` | str | |
| R | `department` | str | role-dependent |
| R | `academicYear` | int | students only |
| D | `userSummary` | `UserSummary` | updated account |

Errors: `INVALID_REQUEST`, `DUPLICATE`, `NOT_FOUND`.

#### `DELETE_USER`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `userId` | int | required; must not belong to an administrator |

`D`: empty. Errors: `NOT_FOUND`, `FORBIDDEN` (administrator accounts cannot be deleted).

#### `CREATE_COURSE`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `courseName` | str | required |
| R | `description` | str | optional |
| R | `capacity` | int | required, `>= 0` |
| R | `schedule` | str | required by the details screen |
| R | `instructorId` | int | optional; must exist |
| D | `course` | `Course` | created course |

Errors: `INVALID_REQUEST`, `NOT_FOUND` (instructor).

#### `UPDATE_COURSE`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `courseId` | int | required |
| R | `courseName` | str | |
| R | `description` | str | |
| R | `capacity` | int | must not drop below current enrollment |
| R | `schedule` | str | |
| D | `course` | `Course` | updated course |

Errors: `INVALID_REQUEST`, `NOT_FOUND`, `CAPACITY_EXCEEDED`.

#### `DELETE_COURSE`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `courseId` | int | required |

`D`: empty. Errors: `NOT_FOUND`.

#### `ASSIGN_INSTRUCTOR`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| R | `courseId` | int | required |
| R | `instructorId` | int / null | `null` unassigns |

`D`: empty. Errors: `NOT_FOUND`.

#### `GET_REGISTRATION_SUMMARY`

| | Name | Type | Notes |
| --- | --- | --- | --- |
| D | `registrationSummaries` | `list<RegistrationSummary>` | `courseId, courseName, instructorName, capacity, enrolledCount, availableSeats` |

Errors: `FORBIDDEN`.

## Model shapes

All models are records in `edu.smartuniversity.shared.models`; fields are written in declaration
order.

| Model | Fields |
| --- | --- |
| `User` | `userId, username, passwordHash, fullName, email, role` |
| `UserSummary` | `userId, username, fullName, email, role` |
| `Student` | `studentId, userId, department, academicYear` |
| `Instructor` | `instructorId, userId, department` |
| `Course` | `courseId, courseName, description, capacity, instructorId, schedule` |
| `Enrollment` | `enrollmentId, studentId, courseId, enrollmentDate, status` |
| `Grade` | `gradeId, enrollmentId, grade, remarks` |
| `CourseDetails` | `courseId, courseName, description, capacity, instructorId, instructorName, schedule, enrolledCount, availableSeats` |
| `EnrolledStudent` | `studentId, fullName, department, academicYear, enrollmentId, status, grade, remarks` |
| `RegistrationSummary` | `courseId, courseName, instructorName, capacity, enrolledCount, availableSeats` |
| `GradeRecord` | `enrollmentId, courseId, courseName, grade, remarks` |

`User.passwordHash` is internal to the server. It is never placed in a response; use
`UserSummary` for client-facing account data.

## Example: registration flow

1. Client sends `LOGIN {username, password}`.
2. Server replies `{success=true, message, data:{sessionToken, userSummary}}`.
3. Client sends `GET_COURSES {sessionToken, search?}`.
4. Client sends `REGISTER_COURSE {sessionToken, studentId, courseId}`.
5. Server runs the capacity/duplicate checks in one transaction and replies
   `{success=true, message, data:{enrollmentId, status}}` or
   `{success=false, message:"Course is full", data:{errorCode:"COURSE_FULL"}}`.
