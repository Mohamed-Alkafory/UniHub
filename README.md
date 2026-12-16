# UniHub

**UniHub** is a client-server university management system built as a college team project. The
JavaFX client talks to a Java application server over TCP sockets; the server owns all MySQL access
through JDBC.

> **Status: implemented.** All 23 protocol operations (authentication, student, instructor and
> administrator features) are wired through the TCP server to MySQL via JDBC. The client talks to
> the server through the shared binary protocol; passwords are stored and checked as SHA-256
> hashes, and sessions are required for every operation except `LOGIN`.

## Architecture

```mermaid
flowchart LR
    subgraph Client["JavaFX client"]
        UI["FXML views + controllers"]
        NETC["ClientNetwork<br/>(background thread)"]
    end
    subgraph Server["Application server"]
        SRV["ServerSocket<br/>ExecutorService"]
        H["ClientHandler"]
        D["RequestDispatcher"]
        SVC["Services"]
        DAO["DAOs + JDBC"]
    end
    DB[("MySQL 8")]

    UI --> NETC
    NETC -- "TCP + shared Codec" --> SRV
    SRV --> H --> D --> SVC --> DAO --> DB
```

- `shared` — models, `Operation`, `Request`/`Response`, and the single `Codec`.
- `server` — connection handling, dispatch, services, DAOs, JDBC configuration.
- `client` — JavaFX screens and the socket client. It depends on `shared` only: no server code and
  no JDBC driver.

More detail in [`docs/architecture.md`](docs/architecture.md); the wire contract is in
[`docs/protocol.md`](docs/protocol.md).

## Features (scope)

**Student** — log in/out, view and update profile, browse courses and details, register/drop a
course, view registered courses and grades.

**Instructor** — view assigned courses and class lists, view course enrollment, enter/update grades.

**Administrator** — manage student/instructor accounts and courses, assign instructors, set
capacity, view registration summaries.

The optional advanced features in `docs/requirements.md` section 10 are out of scope.

## Stack

| Layer | Technology |
| --- | --- |
| Language | Java 21 |
| UI | JavaFX 21 (FXML) |
| Build | Maven multi-module |
| Networking | TCP sockets, `DataInputStream` / `DataOutputStream` |
| Database | MySQL 8+ via JDBC (`mysql-connector-j`) |
| Tests | JUnit 5 |

No frameworks: no Spring, no Hibernate.

## Prerequisites

- JDK 21 (`java -version` shows 21)
- Maven 3.9+
- MySQL 8 or newer running locally

## Setup

```bash
git clone https://github.com/Mohamed-Alkafory/JAVA-INTEGRATED-PROJECT.git
cd JAVA-INTEGRATED-PROJECT
mvn clean install
```

### 1. Create the database

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p smart_university < database/seed.sql
```

### 2. Configure the server database connection

```bash
cp server/src/main/resources/db.properties.example server/src/main/resources/db.properties
```

Then edit `server/src/main/resources/db.properties` with your MySQL URL, user and password.
On Windows PowerShell use `Copy-Item` instead of `cp`. **Never commit `db.properties`.**

### 3. Run the server

```bash
mvn -pl server exec:java
```

The server listens on port `5000`. Override it with an argument or the `SMART_UNI_PORT`
environment variable (all network settings are listed in the table below):

```bash
mvn -pl server exec:java -Dexec.args=5050
```

On PowerShell pass `-Dexec.args=5050` without quotes (quotes around only the value get split
incorrectly). Alternatively set `SMART_UNI_PORT` before starting:

```powershell
$env:SMART_UNI_PORT = "5050"
mvn -pl server exec:java
```

#### Server network settings

Each setting is optional. Sources, strongest first: command-line argument / system property,
environment variable, `server/src/main/resources/server.properties` (copy it from
`server.properties.example`; git-ignored), default.

| Setting | System property | `server.properties` key | Default |
| --- | --- | --- | --- |
| Port | `smartuni.server.port` (or argument 1, or `SMART_UNI_PORT`) | `server.port` | `5000` |
| Worker threads = max connected clients | `smartuni.server.poolSize` | `server.poolSize` | `16` |
| Idle timeout (seconds) | `smartuni.server.idleTimeoutSeconds` | `server.idleTimeoutSeconds` | `300` |

When all workers are busy, a new client receives a "Server is busy" reply instead of hanging.
Press `Ctrl+C` to stop the server: it disconnects every client cleanly first.

### 4. Run the client

In a second terminal:

```bash
mvn -pl client javafx:run
```

The login window opens. Sign in with one of the demo accounts below. Point the client at another
host/port with `-Dsmartuni.server.host=...` / `-Dsmartuni.server.port=...` or a `client.properties`
file (see `client/src/main/resources/client.properties.example`, which also lists the connect and
read timeouts). If the server is not running, the login screen shows
"Cannot connect to the server at localhost:5000. Make sure the server is running."

> If `javafx:run` cannot find JavaFX, make sure the `client` module was installed by the
> `mvn clean install` step above, and that `JAVA_HOME` points at JDK 21.

### Demo accounts (seed data)

Passwords are stored only as hashes. These are the plain passwords used to generate them:

| Username | Password | Role |
| --- | --- | --- |
| `admin` | `Admin@123` | ADMIN |
| `instructor1` | `Instructor@123` | INSTRUCTOR |
| `student1` | `Student@123` | STUDENT |
| `student2` | `Student@123` | STUDENT |
| `student3` | `Student@123` | STUDENT |

These accounts are inserted by `database/seed.sql` and are ready to use once the database has been
created and seeded as described above. The seed also contains three courses and two enrollments;
`Database Systems` has capacity 2 so the last-seat rule can be demonstrated.

## Project structure

```
.
├── pom.xml                  Parent POM (Java 21, JavaFX, MySQL, JUnit)
├── shared/                  Contracts used by both sides
│   └── src/main/java/edu/smartuniversity/shared/
│       ├── models/          User, Student, Instructor, Course, Enrollment, Grade, read models
│       ├── operations/      Operation enum
│       ├── requests/        Request
│       ├── responses/       Response
│       └── protocol/        Codec, ProtocolKeys
├── server/                  Application server
│   └── src/main/java/edu/smartuniversity/server/
│       ├── network/         UniversityServer, ClientHandler, ServerConfig
│       ├── handlers/        RequestDispatcher, RequestHandler and operation handlers
│       ├── services/        Service interfaces and implementations
│       ├── concurrency/     CourseLockManager
│       ├── dao/             DAO interfaces and JDBC DAO implementations
│       ├── connection/      DatabaseConfig, ConnectionFactory
│       └── security/        PasswordHasher, Session, SessionStore
├── client/                  JavaFX client
│   ├── src/main/java/edu/smartuniversity/client/
│   │   ├── controllers/     FXML controllers
│   │   ├── api/             ApiClient, Responses
│   │   ├── ui/              AppNavigator, Session, Validation
│   │   └── network/         ClientConfig, ServerConnection, ClientNetwork
│   └── src/main/resources/edu/smartuniversity/client/views/  FXML
├── database/                schema.sql, seed.sql
├── docs/                    requirements.md, protocol.md, architecture.md
└── .github/                 ISSUE_TEMPLATE, PULL_REQUEST_TEMPLATE.md, CODEOWNERS, workflows/ci.yml
```

## Team roles (4 members)

| Member | Role | Owns |
| --- | --- | --- |
| 1 | GUI developer | `client/**` except `client/**/network/**` — JavaFX screens, FXML, navigation, input validation, user feedback |
| 2 | Database developer | `database/**`, `server/**/dao/**`, `server/**/connection/**` — schema, SQL scripts, JDBC, data integrity |
| 3 | Networking developer | `shared/protocol/**`, `server/**/network/**` (ServerSocket, connection handling), `client/**/network/**` (client Socket) — codec/protocol, connection errors and disconnects |
| 4 | Server logic & integration (project lead) | `server/**/handlers/**`, `server/**/services/**`, `server/**/security/**`, `server/**/concurrency/**` — request dispatcher and handlers, services, authentication, role checks, ExecutorService, synchronization and transactions, integration tests, CI/docs |

TODO tags map directly to owners: `TODO(gui)` → member 1, `TODO(db)` → member 2,
`TODO(network)` → member 3, `TODO(logic)` → member 4.
`server/**/network/UniversityServer.java` is shared: its `ServerSocket` belongs to member 3 and its
`ExecutorService` policy belongs to member 4.

Work on branches (`feat/...`, `fix/...`, `chore/...`), open a pull request, and never push directly
to `main`. See [`CONTRIBUTING.md`](CONTRIBUTING.md) and `.github/CODEOWNERS`.

## Documentation

- [`docs/requirements.md`](docs/requirements.md) — project scope (source of truth)
- [`docs/protocol.md`](docs/protocol.md) — operations, request/response fields, errors
- [`docs/architecture.md`](docs/architecture.md) — modules, threading, transactions

## License

MIT — see [`LICENSE`](LICENSE).
