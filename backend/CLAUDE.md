# Backend — Coding Standards (Java / Spring Boot)

This file governs the **backend** module only. Frontend and analytics have their own `CLAUDE.md`. Detailed rules in `.claude/rules/` extend these standards.

Stack: **Java 17+, Spring Boot 3.x, Spring Data JPA (Hibernate), PostgreSQL, Flyway, HikariCP, JUnit 5, JaCoCo**.

---

## Layered architecture (non-negotiable)

```
src/main/java/<base-package>/
├── controller/   # @RestController only — parse request, call service, return response
├── service/      # @Service — business logic; orchestrates repositories
├── repository/   # Spring Data JPA interfaces; @Query for non-derived queries
├── entity/       # @Entity / JPA models
├── dto/          # request / response DTOs (never expose entities directly)
├── exception/    # custom domain exceptions + @RestControllerAdvice handler
├── config/       # @Configuration beans
└── util/         # stateless helpers
```

- **Controllers must not contain business logic.** Parse, validate, delegate, return.
- **Services must not contain SQL or `EntityManager` calls.** They call repositories.
- **One public class per file.** No bundling of unrelated types.
- DTOs cross HTTP boundaries; entities never do.

## Java / Spring rules

- **Constructor injection only.** No `@Autowired` on fields. Make injected dependencies `final`.
- No `var` for fields. `var` is fine for short-lived locals only when the type is obvious from the right side.
- Prefer immutable value types (`record` for DTOs, `final` fields for collaborators).
- Annotate validation at the controller boundary: `@Valid @RequestBody Dto`.
- `@Transactional` lives on **service methods** (not on controllers, not on repositories). Read-only queries: `@Transactional(readOnly = true)`.
- Use SLF4J (`org.slf4j.Logger` via `LoggerFactory`). **Never** `System.out.println` or `e.printStackTrace()`.
- Configuration only via `@Value` / `@ConfigurationProperties`. No hardcoded URLs, ports, timeouts, file paths.

## JPA / Hibernate rules

- Default fetch type is **LAZY** for `@ManyToOne` / `@OneToOne`. Override only with a documented reason.
- No `SELECT *`. Use JPQL/HQL with explicit fields, or projections (interface-based or DTO).
- Use `@Query` (with named or positional parameters) for anything beyond derived names. **Never** string-concatenate JPQL or SQL.
- Native SQL must use `?1`/`:name` binding. **Zero tolerance** for string interpolation in queries.
- Schema changes go through **Flyway migrations only** (`src/main/resources/db/migration/V<n>__*.sql`). Never edit existing applied migrations — write a new one.
- `spring.jpa.hibernate.ddl-auto=validate` in non-dev profiles. Do not change without team agreement.

## Error handling

- Wrap external calls (DB, HTTP, file I/O, parsing, encryption) appropriately. Catch the **narrowest** exception type first.
- Define **custom domain exceptions** in `exception/` (e.g., `ResourceNotFoundException`, `DuplicateResourceException`, `InvalidInputException`). Never throw raw `RuntimeException("...")`.
- Map exceptions to HTTP status via a single `@RestControllerAdvice`:
  - 400 — validation / bad input (`MethodArgumentNotValidException`, custom `InvalidInputException`)
  - 401 / 403 — authentication / authorization
  - 404 — `*NotFoundException`
  - 409 — uniqueness conflicts
  - 422 — semantic validation
  - 500 — fallback only; log full stack, return sanitized body
- **Never leak stack traces** to clients. Log with context (operation, ids, sanitized inputs), respond with a stable error shape.
- Empty `catch` blocks are forbidden.

## Security

- **Parameterize every SQL query.** No string concatenation, no `String.format`, no `+`. This rule has no exceptions.
- Sanitize and validate all controller input (`jakarta.validation` annotations + custom validators).
- Hash passwords with a vetted KDF (BCrypt/Argon2/scrypt) — never store plaintext, MD5, or SHA-1.
- **Never log** secrets, credentials, full PII (passwords, tokens, JWTs, SSNs, credit cards, encryption keys).
- PII at rest: encrypt with a key from configuration / secret store — never hardcoded.
- CORS: explicit origins only. No `*` with credentials.
- Apply rate limiting on auth and other abuse-prone endpoints.
- Secure headers (CSP, HSTS, X-Content-Type-Options) via Spring Security where applicable.

## Testing

- **Every public method on a service or repository has at least one test.** Coverage gate: **≥80%** (JaCoCo). Critical paths (auth, money/financial math, crypto) target 100%.
- Unit tests use in-memory DB (e.g., H2) where appropriate; integration tests against the real DB (PostgreSQL) are tagged `@Tag("integration")`.
- Controller tests use `@WebMvcTest` + `MockMvc`.
- Repository tests use `@DataJpaTest` slice.
- Service tests mock repositories with Mockito; do not boot the full context unless needed.
- Test names: `methodUnderTest_condition_expectedResult`.
- Cover happy path, edge cases, error paths. **Never** commit a failing or `@Disabled` test without a linked ticket.

## Database

- Constraints (`NOT NULL`, `UNIQUE`, `FOREIGN KEY`, `CHECK`) live in **migrations**, not just in entity annotations.
- Index every column used in a `WHERE`, `JOIN`, or `ORDER BY`. Add the index in a migration.
- All multi-row writes happen in a single transaction (handled by `@Transactional` on the service).
- HikariCP is the connection pool — do not create raw connections.
- Zero-downtime migrations: avoid renaming columns, avoid adding `NOT NULL` to existing tables without a default, backfill in a separate step.

## Configuration & secrets

- All env vars referenced via `${VAR}` in `application.properties` / `application-<profile>.properties`.
- Never hardcode credentials, URLs, ports, or timeouts in code.
- Profiles for `dev`, `test`, `staging`, `prod` — never branch on hostnames or env vars in code.
- Secrets loaded from a secret store / environment, never committed.

## Don't

- Don't put `@Autowired` on fields.
- Don't call repositories from controllers.
- Don't use `EntityManager` directly outside repository code.
- Don't log sensitive data.
- Don't commit `.env`, `application-local.properties`, or generated SQL dumps.
- Don't add heavyweight dependencies without team approval.
- Don't bypass migrations to fix schema "just this once".
- Don't catch `Exception` and swallow it.
