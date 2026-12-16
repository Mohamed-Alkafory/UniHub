# UniHub

**UniHub** is a Smart University Management System and college team project. A JavaFX client
talks to a separate Java application server over TCP sockets; only the server talks to MySQL
through JDBC. It covers students, instructors and administrators.

## Architecture

```mermaid
flowchart LR
    UI["JavaFX views + controllers"] --> NETC["ClientNetwork<br/>(background thread)"]
    NETC -- "TCP socket + shared Codec" --> SRV["ServerSocket + ExecutorService"]
    SRV --> H["ClientHandler"] --> D["RequestDispatcher"] --> SVC["Services"] --> DAO["JDBC DAOs"] --> DB[("MySQL")]
```

- `shared` — models, `Operation`, `Request`/`Response`, `Codec`, `ProtocolKeys`. No dependencies.
- `server` — TCP connections, request dispatch, session/role checks, services, DAOs, MySQL config.
- `client` — JavaFX screens/controllers and the socket client. Depends on `shared` only; it never
  imports server code or the JDBC driver.

Details: [`docs/architecture.md`](docs/architecture.md) and [`docs/protocol.md`](docs/protocol.md).

## Features

- **Student** — log in/out, view and update profile, browse/search courses and course details,
  register for or drop a course, view registered courses and grades.
- **Instructor** — view assigned courses, class lists and course enrollment, enter/update grades.
- **Administrator** — create/edit/delete accounts, create/update/delete courses, assign
  instructors, set capacity, view registration summaries.
- The optional features in `docs/requirements.md` section 10 are out of scope.

Stack: Java 21, JavaFX 21 (FXML), Maven multi-module, TCP sockets with
`DataInputStream`/`DataOutputStream` and a shared binary `Codec`, MySQL 8+ via JDBC, JUnit 5.
No Spring or Hibernate.

## Requirements

- JDK 21
- Maven 3.9+
- MySQL 8 or newer running locally

## Setup

```bash
git clone https://github.com/Mohamed-Alkafory/UniHub.git
cd UniHub
mvn clean install
```

### 1. Create and seed the database

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p smart_university < database/seed.sql
```

### 2. Configure the server database connection

```bash
cp server/src/main/resources/db.properties.example server/src/main/resources/db.properties
```

Edit `server/src/main/resources/db.properties` with your MySQL URL, username and password.
On Windows PowerShell use `Copy-Item`. `db.properties` is git-ignored; **never commit it**.

## Run

Open two terminals in the project root.

**Terminal 1 — server:**

```bash
mvn -pl server exec:java
```

The server listens on port `5000`. Choose another port with an argument, environment variable or
system property:

```bash
mvn -pl server exec:java -Dexec.args=5050
```

```powershell
$env:SMART_UNI_PORT = "5050"; mvn -pl server exec:java
```

Optional server settings (see `server.properties.example` and `ServerConfig`):

| Setting | System property | Environment / file | Default |
| --- | --- | --- | --- |
| Port | `smartuni.server.port` | argument, `SMART_UNI_PORT`, `server.port` | `5000` |
| Worker threads = max clients | `smartuni.server.poolSize` | `server.poolSize` | `16` |
| Idle timeout (seconds) | `smartuni.server.idleTimeoutSeconds` | `server.idleTimeoutSeconds` | `300` |

When all workers are busy, an extra client gets a "Server is busy" reply. `Ctrl+C` shuts the
server down cleanly.

**Terminal 2 — client:**

```bash
mvn -pl client javafx:run
```

The login window opens. To point the client at another host/port, use
`-Dsmartuni.server.host=...` / `-Dsmartuni.server.port=...` or copy
`client/src/main/resources/client.properties.example` to `client.properties`. If the server is
not running, the login screen shows a connection error.

Run the tests with:

```bash
mvn test
```

## Demo accounts (seed data)

| Username | Password | Role |
| --- | --- | --- |
| `admin` | `Admin@123` | ADMIN |
| `instructor1` | `Instructor@123` | INSTRUCTOR |
| `student1` | `Student@123` | STUDENT |
| `student2` | `Student@123` | STUDENT |
| `student3` | `Student@123` | STUDENT |

The seed contains three courses and two enrollments; `Database Systems` has capacity 2 so the
last-seat rule can be demonstrated. Passwords are stored only as SHA-256 hashes.

## Project structure

```text
pom.xml                  Parent POM (Java 21, JavaFX, MySQL, JUnit)
shared/                  Models, Operation, Request/Response, Codec, ProtocolKeys
server/
  src/main/java/edu/smartuniversity/server/
    ServerMain.java      Wiring of services, handlers and server
    network/             UniversityServer, ClientHandler, ServerConfig
    handlers/            RequestDispatcher, RequestHandler and one handler per operation
    services/            Business rules and transactions
    concurrency/         CourseLockManager
    dao/                 DAO interfaces and JDBC implementations
    connection/          DatabaseConfig, ConnectionFactory
    security/            PasswordHasher, Session, SessionStore
client/
  src/main/java/edu/smartuniversity/client/
    ClientApp.java       JavaFX entry point
    controllers/         FXML controllers
    api/                 ApiClient, Responses
    ui/                  AppNavigator, Session, Validation, Dialogs, Format, Tables
    network/             ClientConfig, ServerConnection, ClientNetwork, NetworkException
  src/main/resources/edu/smartuniversity/client/views/   FXML views
database/                schema.sql, seed.sql
docs/                    requirements.md, protocol.md, architecture.md
.github/                 issue/PR templates, CODEOWNERS, CI workflow
```

## Team roles (4 members)

| Member | Role | Owns |
| --- | --- | --- |
| 1 | GUI developer | `client/**` except `client/**/network/**` — FXML screens, controllers, navigation, validation, user feedback |
| 2 | Database developer | `database/**`, `server/**/dao/**`, `server/**/connection/**` — schema, SQL, JDBC, data integrity |
| 3 | Networking developer | `shared/protocol/**`, `server/**/network/**` (socket lifecycle), `client/**/network/**` — protocol, codec, connection errors/disconnects |
| 4 | Server logic & integration | `server/**/handlers/**`, `server/**/services/**`, `server/**/security/**`, `server/**/concurrency/**` — dispatch, services, authentication, roles, executor policy, synchronization/transactions, integration tests, CI/docs |

`UniversityServer` is shared: its `ServerSocket`/accept loop belongs to member 3 and its
`ExecutorService` policy belongs to member 4. Work on `feat/`, `fix/` or `chore/` branches and
open a pull request; never push directly to `main`.

## Known limitations

- Passwords use unsalted SHA-256 (appropriate for this course scope, not production).
- Sessions are in-memory UUID tokens with no expiry; a server restart signs everyone out.
- The last-seat guard is a per-course in-process lock plus a transaction; there is no
  `SELECT ... FOR UPDATE` row lock, so it relies on a single server instance.
- The admin course screen's instructor picker sends `userId`, while `ASSIGN_INSTRUCTOR` expects
  `instructors.instructor_id`; assigning an instructor from the GUI therefore fails with
  `Instructor not found` when those ids differ (including the seed data).

## Documentation

- [`docs/requirements.md`](docs/requirements.md) — project scope (source of truth)
- [`docs/protocol.md`](docs/protocol.md) — operations, fields and errors (some notes are stale;
  the implemented code and `ProtocolKeys` are authoritative)
- [`docs/architecture.md`](docs/architecture.md) — modules, threading, transactions

## License

MIT — see [`LICENSE`](LICENSE).
