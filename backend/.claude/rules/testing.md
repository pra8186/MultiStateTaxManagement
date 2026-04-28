# Backend Testing Rules

## What to test

- Every public method on a `@Service` and `@Repository` (custom queries) has at least one test.
- Every controller endpoint has at least one test.
- Coverage gate: **≥80%** (JaCoCo). Critical paths (auth, money/financial math, crypto) target 100%.
- Cover happy path, edge cases (null, empty, boundary), error paths.

## Layers and tools

- **Service tests** — Mockito for repositories. Don't boot the full Spring context unless needed.
- **Repository tests** — `@DataJpaTest` slice with an in-memory DB by default (e.g., H2).
- **Controller tests** — `@WebMvcTest` + `MockMvc`, mock services with `@MockBean`.
- **Integration tests against the real DB (PostgreSQL)** — tagged `@Tag("integration")`. Run via a dedicated Gradle/Maven task.
- **Full-context tests** — `@SpringBootTest` only when verifying wiring across all layers; expensive, use sparingly.
- **Testcontainers** preferred over a separately-managed DB for integration tests when feasible.

## Tagging

```java
@Test
@Tag("integration")
void schemaValidation_acrossFlywayAndHibernate() { ... }
```

The default `test` task should exclude `@Tag("integration")`. A separate `integrationTest` task includes only them.

## Naming

- Class: `<SubjectUnderTest>Test` (e.g. `OrderServiceTest`).
- Method: `methodUnderTest_condition_expectedResult`:
  - `createUser_whenEmailDuplicate_throwsConflictException`
  - `calculateTotal_withZeroQuantity_returnsZero`
  - `findByStatus_whenNoMatches_returnsEmptyList`

## Structure

- One test class per source class. Mirror package structure: `com.example.service.OrderService` ↔ `com.example.service.OrderServiceTest`.
- Arrange / Act / Assert. Use blank lines or comments to separate the three.
- One assertion concept per test (multiple `assertThat` lines on the same outcome are fine; multiple unrelated outcomes split into separate tests).

## Anti-patterns to avoid

- `Thread.sleep()` in tests — use `Awaitility` if you must wait, or refactor to remove timing dependency.
- Tests with no assertion.
- Tests catching `Exception` and continuing.
- Tests sharing mutable state via `static` fields.
- Tests that depend on test order (use `@TestMethodOrder` only when explicitly testing ordered behavior).
- Integration tests not tagged `@Tag("integration")` when they hit the real database.
- Mocking what you don't own — prefer real classes for value objects and DTOs.
- Testing private methods directly — test through the public surface.

## Mocking

- Mock collaborators (repositories, external clients), not value types.
- Verify behavior with `verify(...)` only when the *interaction* is the contract; otherwise assert on the result.
- Don't mock the class under test.
- Don't mock final classes / static methods unless the test is specifically about that boundary (use `mockito-inline` deliberately).

## Test data

- Builders or `@BeforeEach` factory methods over deeply nested object construction in each test.
- Keep test data minimal — only set the fields the test cares about.

## In-memory vs real DB

- In-memory DBs (e.g., H2) are sufficient for entity mapping, basic CRUD, and constraint validation.
- Anything DB-specific (Flyway migrations, `JSONB`, partial indexes, vendor functions) requires an integration test against the real DB.

## Don't

- Don't commit a failing or skipped test (`@Disabled` without a linked ticket).
- Don't disable assertions with `assertTrue(true)` or `// TODO assert`.
- Don't write a test that would pass even if the code was deleted.
- Don't rely on production data fixtures that drift from real schema.
