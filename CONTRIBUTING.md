# Contributing

Thanks for working on the Smart University Management System. This guide keeps four people moving
in parallel without stepping on each other.

## Ground rules

- Never push directly to `main`. `main` only moves through reviewed pull requests.
- Keep module boundaries: `client` depends on `shared` only; it must never import `server` or JDBC.
- Update `docs/protocol.md` whenever you add or change an operation.
- Do not commit secrets. `db.properties` and `client.properties` are git-ignored.

## Branch naming

```
feat/<short-description>      new feature
fix/<short-description>       bug fix
chore/<short-description>     build, tooling, docs, refactor
test/<short-description>      tests only
```

Examples: `feat/student-course-registration`, `fix/grade-null-remarks`,
`chore/project-setup`, `test/codec-round-trip`.

## Commit messages

Use Conventional Commits:

```
<type>(<scope>): <short imperative summary>
```

- `type`: `feat`, `fix`, `chore`, `docs`, `test`, `refactor`, `build`, `ci`.
- `scope`: module or area, e.g. `shared`, `server`, `client`, `db`, `ci`.

Examples:

```
feat(server): implement AuthService login
fix(client): keep network calls off the FX thread
docs(protocol): document REGISTER_COURSE errors
```

Keep the subject under ~72 characters. Explain *why* in the body when it is not obvious.

## Pull request flow

1. Branch from the latest `main`.
2. Make focused commits; avoid unrelated changes in one PR.
3. Run `mvn clean install` locally and make sure it passes.
4. Open a PR using the template; link the related issue.
5. Request a review from the owner of the touched area (see `.github/CODEOWNERS`).
6. Address review comments, then squash-merge once approved and CI is green.

A PR should be small enough to review in one sitting. If a feature spans modules, split it into
`shared` contract first, then `server`, then `client`.

## Code style

- Java 21. Use `var` only when the type is obvious.
- 4-space indentation, LF line endings, UTF-8 (see `.editorconfig`).
- Package root is `edu.smartuniversity`.
- Prefer records for immutable models.
- Keep controllers thin: validation and navigation only, no SQL, no socket code.
- Never block the JavaFX application thread. Use `ClientNetwork.sendAsync`.
- Use `PreparedStatement` for every query with input.
- DAOs take a `java.sql.Connection`; services own transactions.

## Adding an operation

1. Add the constant to `shared/operations/Operation.java`.
2. Document it in `docs/protocol.md` (request fields, response data, errors).
3. Add any new model to `shared/models` and teach `Codec` to read/write it.
4. Add a server `RequestHandler` and wire it in `RequestDispatcher`.
5. Add client networking/controller code.
6. Add tests (a codec round-trip plus a service test where practical).

## Tests

- Run the whole build: `mvn clean install`.
- Run one module: `mvn -pl shared test`.
- New behaviour needs a test where practical. Do not leave failing tests on `main`.

## Reporting bugs / requesting work

Use the issue templates in `.github/ISSUE_TEMPLATE`.

## Contributor Covenant

By participating you agree to follow our [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md).
