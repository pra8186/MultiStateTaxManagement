# CLAUDE.md — Project Coding Standards

This document enforces production-level coding practices for the **CloudDatabaseandSQL** capstone project. All contributors (human and AI) must follow these rules.

---

## Testing Requirements

- **Write a test for every function.** No function should be merged without at least one corresponding unit test.
- Write tests **before or alongside** the implementation, not as an afterthought.
- Tests must cover: happy path, edge cases, and error/failure scenarios.
- Use descriptive test names that explain _what_ is being tested and _what_ the expected outcome is (e.g., `test_create_user_returns_error_on_duplicate_email`).
- Maintain **minimum 80% code coverage**. Aim for higher on critical paths (database operations, auth, API handlers).
- Never commit code that breaks existing tests. Run the full test suite before pushing.

## Code Quality

- **No dead code.** Remove unused imports, variables, functions, and commented-out blocks before committing.
- **No hardcoded secrets.** Database credentials, API keys, and passwords must come from environment variables or a secrets manager. Never commit `.env` files.
- **No magic numbers or strings.** Use named constants with clear intent.
- **Keep functions small and single-purpose.** A function should do one thing. If it needs a comment explaining _what_ it does, it should be split up.
- **Use meaningful names.** Variables, functions, classes, and files should have self-documenting names. Avoid abbreviations unless universally understood (`id`, `url`, `db` are fine; `tmp_val2` is not).

## Error Handling & Try-Catch

- **Use try-catch (try-except) blocks wherever an operation can fail.** This is mandatory for:
  - Database queries and connections
  - File I/O operations (read, write, delete)
  - External API calls and HTTP requests
  - JSON/XML parsing
  - Environment variable lookups
  - Type conversions and data transformations
- **Never leave a catch block empty.** Every catch must at minimum log the error with context (what operation failed, with what input).
- Use **specific exception types** rather than catching generic `Exception` or `Error`. Catch the narrowest exception first, then broader ones.
- **Always include a finally block** when resources need cleanup (database connections, file handles, streams).
- Return meaningful error messages that help the caller understand what went wrong and how to fix it.
- **Use custom error/exception classes** for domain-specific failures (e.g., `UserNotFoundException`, `InvalidQueryError`) instead of throwing generic errors with message strings.
- In API handlers, catch errors and return proper HTTP status codes (400 for bad input, 404 for not found, 500 for server errors) — never let raw stack traces leak to the client.
- Validate all external input (user input, API request bodies, query parameters) at system boundaries.

## Security

- **Parameterize all SQL queries.** Never use string concatenation or f-strings to build SQL. This is non-negotiable.
- Sanitize and validate all user input before processing.
- Follow the principle of **least privilege** for database users and IAM roles.
- Never log sensitive data (passwords, tokens, PII).
- Keep dependencies up to date and audit for known vulnerabilities.

## Database Practices

- **Write migrations for every schema change.** Do not manually alter production databases.
- Use **transactions** for operations that modify multiple rows or tables.
- Add proper **indexes** for columns used in WHERE clauses and JOINs.
- Avoid `SELECT *` — explicitly list the columns you need.
- Always set appropriate **constraints** (NOT NULL, UNIQUE, FOREIGN KEY) at the database level, not just in application code.

## Git & Version Control

- Write **clear, concise commit messages** that explain _why_ the change was made.
- Keep commits **atomic** — one logical change per commit.
- Never commit directly to `main`. Use feature branches and merge/pull requests.
- Every PR must include: code changes, corresponding tests, and updated documentation if behavior changed.

## Documentation

- Document **public APIs** (endpoints, request/response formats, status codes).
- Add inline comments only where the _why_ is not obvious from the code. Do not comment _what_ the code does if the code is readable.
- Keep the README up to date with setup instructions, environment requirements, and how to run tests.

## Code Review Checklist

Before submitting or approving any code, verify:

- [ ] Every new function has tests
- [ ] All tests pass
- [ ] No secrets or credentials in the code
- [ ] SQL queries are parameterized
- [ ] Try-catch blocks wrap all operations that can fail (DB, I/O, APIs, parsing)
- [ ] No empty catch blocks — every catch logs or propagates the error
- [ ] Errors are handled, not swallowed
- [ ] No dead code, debug print statements, or console.log/print left behind
- [ ] Function and variable names are descriptive
- [ ] Input validation exists at system boundaries
- [ ] Database changes have corresponding migrations
- [ ] File is placed in the correct directory per the layered structure
- [ ] Business logic is in services, not in controllers or repositories
- [ ] Logger is used instead of print/console.log
- [ ] Type annotations/hints are present

## Production-Level File Structure

- **Follow a strict layered architecture.** Every project must have clearly separated directories for:
  - `src/` or `app/` — all application source code lives here, never in the root
  - `config/` — configuration files, environment loaders, and app settings
  - `controllers/` or `routes/` — API route handlers and request/response logic only
  - `services/` — business logic layer; controllers call services, never the database directly
  - `models/` or `entities/` — data models, schemas, and ORM definitions
  - `repositories/` or `dao/` — all database access logic isolated here
  - `middlewares/` — authentication, authorization, logging, error handling middleware
  - `utils/` or `helpers/` — shared utility functions (date formatting, validators, etc.)
  - `errors/` or `exceptions/` — custom error/exception class definitions
  - `tests/` — mirrors the `src/` structure; every source file has a corresponding test file
  - `migrations/` — database migration scripts
- **Never put business logic in controllers.** Controllers handle HTTP concerns (parsing request, sending response). All logic goes through the service layer.
- **Never put database queries in services.** Services call repositories/DAOs. This keeps the code testable and swappable.
- **One class/module per file.** Do not bundle multiple unrelated classes or functions into a single file.
- Configuration lives in environment variables, not in source code. Use a dedicated config loader module.
- Keep the project root clean — only config files (package.json, requirements.txt, docker-compose.yml, .env.example) belong at the root level.

## Production-Level Coding Practices

- **Follow the Single Responsibility Principle.** Every function, class, and module should have one reason to change.
- **Use dependency injection** instead of hardcoding dependencies. Pass database connections, services, and clients as parameters or through constructors.
- **Use a logger, not print statements.** All logging must go through a proper logging framework with log levels (DEBUG, INFO, WARN, ERROR). Never use print/console.log in production code.
- **Use environment-based configuration.** The application must behave differently based on environment (development, staging, production) without code changes — only config changes.
- **Use connection pooling** for database connections. Never open a new connection per request.
- **Implement graceful shutdown.** The application must handle termination signals (SIGTERM, SIGINT) and clean up resources (close DB connections, finish in-flight requests) before exiting.
- **Use linting and formatting tools.** All code must pass the project's linter with zero warnings before committing. Configure and enforce consistent formatting.
- **Follow the DRY principle.** If the same logic appears in more than two places, extract it into a shared utility or service method.
- **Use type annotations/type hints** wherever the language supports them. This catches bugs early and serves as documentation.
- **Use constants and enums** for fixed sets of values (status codes, roles, config keys). Never scatter raw strings or numbers across the codebase.
- **Apply rate limiting, pagination, and timeouts** on all external-facing API endpoints. No endpoint should return unbounded data or allow unlimited requests.
- **Write idempotent operations** where possible, especially for database writes and API endpoints exposed to retries.
- **Never trust client-side data.** Re-validate everything server-side regardless of frontend validation.

---

**If you are unsure whether your code meets these standards, it probably doesn't. Fix it before committing.**
