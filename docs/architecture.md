# Architecture

## Overview

The system is a three-layer client-server application. The client never touches the database; only
the server holds JDBC code and database credentials.

```mermaid
flowchart LR
    subgraph Client["Client (JavaFX)"]
        UI["FXML views + controllers"]
        NETC["ClientNetwork<br/>background executor"]
    end

    subgraph Server["Application server"]
        SRV["UniversityServer<br/>ServerSocket + ExecutorService"]
        H["ClientHandler<br/>(one per connection)"]
        D["RequestDispatcher"]
        SVC["Services<br/>(business rules, transactions)"]
        DAO["DAOs<br/>(PreparedStatement, take Connection)"]
        POOL["ConnectionFactory"]
    end

    DB[("MySQL 8")]

    UI --> NETC
    NETC -- "TCP socket<br/>DataInputStream / DataOutputStream<br/>shared Codec" --> SRV
    SRV --> H --> D --> SVC --> DAO --> POOL --> DB
```

## Modules

| Module | Responsibility | May depend on |
| --- | --- | --- |
| `shared` | Models, `Operation`, `Request`/`Response`, `Codec` | nothing |
| `server` | Networking, dispatch, services, DAOs, JDBC connection | `shared`, MySQL driver |
| `client` | JavaFX controllers/views and the socket client | `shared`, JavaFX only |

**Hard rules**

- `client` must not depend on `server`.
- `client` must not depend on the JDBC driver.
- The wire format is defined once, in `shared/protocol/Codec`, and used by both sides.

## Package layout

```
edu.smartuniversity
├── shared
│   ├── models        User, Student, Instructor, Course, Enrollment, Grade, read models
│   ├── operations    Operation enum
│   ├── requests      Request
│   ├── responses     Response
│   └── protocol      Codec, ProtocolKeys
├── server
│   ├── ServerMain
│   ├── network       UniversityServer, ClientHandler
│   ├── handlers      RequestDispatcher, RequestHandler
│   ├── services      AuthService, CourseService, EnrollmentService, ...
│   ├── concurrency   CourseLockManager
│   ├── dao           UserDao, StudentDao, CourseDao, EnrollmentDao, GradeDao, InstructorDao
│   ├── connection    DatabaseConfig, ConnectionFactory
│   └── security      PasswordHasher
└── client
    ├── ClientApp
    ├── controllers   LoginController
    ├── network       ClientConfig, ServerConnection, ClientNetwork
    └── views         FXML under resources (login.fxml)
```

## Team ownership

| Member | Role | Paths | TODO tag |
| --- | --- | --- | --- |
| 1 | GUI developer | `client/**` except `client/**/network/**` | `TODO(gui)` |
| 2 | Database developer | `database/**`, `server/**/dao/**`, `server/**/connection/**` | `TODO(db)` |
| 3 | Networking developer | `shared/protocol/**`, `server/**/network/**`, `client/**/network/**` (sockets, codec, disconnects) | `TODO(network)` |
| 4 | Server logic & integration | `server/**/handlers/**`, `server/**/services/**`, `server/**/security/**`, `server/**/concurrency/**` (dispatch, services, auth, roles, ExecutorService policy, synchronization/transactions, integration tests) | `TODO(logic)` |

`UniversityServer` is shared: the `ServerSocket`/accept loop is networking, the `ExecutorService`
policy is server logic & integration. The reviewer list lives in `.github/CODEOWNERS`.

## Threading model

- **Server.** `UniversityServer` runs a blocking accept loop (networking) and submits each
  `ClientHandler` to a fixed-size `ExecutorService` (pool policy owned by server logic &
  integration). A client keeps its worker for as long as it is connected, so the pool size is also
  the maximum number of clients. When the pool is full the next client is answered with
  "Server is busy" and disconnected, instead of waiting in an invisible queue.
- **Idle clients.** Every connection has a read timeout (`server.idleTimeoutSeconds`, default 300).
  A client that sends nothing for that long is disconnected so it cannot hold a worker forever.
- **Shutdown.** `UniversityServer.shutdown()` stops the accept loop, closes every open client socket
  (this wakes workers blocked in `read()`), then waits up to 3 seconds for the pool to finish.
- **Client.** `ClientNetwork.sendAsync` submits the blocking socket exchange to a single background
  executor and delivers the result back on the JavaFX application thread via `Platform.runLater`.
  The UI is never blocked waiting for a response. The socket transport is networking; the
  controllers/FXML are GUI.
- **One exchange at a time per socket.** `ServerConnection.send` is `synchronized`; a socket carries
  one request followed by one response.
- **Client failures.** `ServerConnection` reports `NetworkException` with a `Kind`
  (`CANNOT_CONNECT`, `TIMEOUT`, `CONNECTION_LOST`) and a message that is safe to show to the user.
  The next request after a failure opens a fresh connection automatically. If a connection that was
  opened earlier turns out to be dead (for example the server closed it for being idle), the request
  is retried once on a new connection; timeouts are never retried.

## Concurrency and data integrity

The critical operation is registering for the last seat. Two layers protect it:

1. **Database transaction (authoritative).** The registration service opens a transaction, checks
   for an existing active enrollment, counts active enrollments for the course, and inserts. The
   `UNIQUE (student_id, course_id)` constraint prevents duplicates even under a race.
2. **In-process lock.** `CourseLockManager` supplies a per-course `ReentrantLock` so the
   check-then-insert window is serialized inside one server process.

For the final implementation, prefer a locking read (`SELECT ... FOR UPDATE` on the course row) or
an atomic conditional insert inside the transaction, because the in-process lock does not protect
across multiple server instances.

## Transactions

DAOs always receive a `java.sql.Connection`; they never open or close one. This lets a service wrap
several DAO calls in a single transaction:

```java
try (Connection connection = connectionFactory.openConnection()) {
    connection.setAutoCommit(false);
    try {
        // multiple DAO calls
        connection.commit();
    } catch (RuntimeException e) {
        connection.rollback();
        throw e;
    }
}
```

## Error handling

- Controllers show `Response.message()` to the user.
- The server never exposes stack traces to clients; unexpected exceptions become
  `Response.error("Internal server error")`.
- Each operation's request fields, response data and error cases are documented in
  [`protocol.md`](protocol.md).

## Security notes

- Passwords are stored as hashes (SHA-256 for the scaffold; see `PasswordHasher`). Upgrade to a
  salted, slow KDF before production.
- `passwordHash` never leaves the server: public account data uses `UserSummary`.
- `PreparedStatement` is required for every query with user input.
- `db.properties` is git-ignored; only `db.properties.example` is committed.
