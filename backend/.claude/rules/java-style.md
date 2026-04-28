# Java Style Rules

## Naming

- Classes: `PascalCase` — nouns or noun phrases (`OrderService`, `UserProfile`).
- Methods: `camelCase` — verbs (`calculateTotal`, `findByEmail`).
- Constants: `UPPER_SNAKE_CASE` (`MAX_RETRIES`, `DEFAULT_PAGE_SIZE`).
- Packages: lowercase, no underscores (`com.example.service`).
- Test classes: `<Subject>Test` (e.g. `OrderServiceTest`); test methods: `methodUnderTest_condition_expectedResult`.

## Types and immutability

- Make all fields `final` unless mutation is required by the framework (JPA entities have non-final fields by necessity).
- Prefer `record` for DTOs and value objects.
- Use `List.of(...)`, `Map.of(...)` for small immutable collections; `Collections.unmodifiableList(...)` for defensive copies.
- Don't use raw types — `List`, `Map` always parameterized.
- Use `BigDecimal` (not `double` / `float`) for money and financial math.

## Variables

- `var` is allowed for **short-lived locals** where the type is obvious from the right side (`var users = userRepository.findAll();`).
- `var` forbidden for fields, parameters, return types, and when the right side is `null`, a lambda, or a literal.

## Methods

- One responsibility per method. If the method needs a comment to explain *what* it does, split it.
- Target ≤30 lines. Hard cap 50.
- ≤3 parameters; bundle into a `record` / DTO above that.
- Prefer early returns over deep nesting.

## Optional and null

- Don't return `null` from a method that could plausibly find nothing — return `Optional<T>`.
- Don't use `Optional` for fields or parameters.
- Don't call `.get()` without `.isPresent()` / `.orElseThrow()`.

## Logging

- `private static final Logger log = LoggerFactory.getLogger(<Class>.class);`
- Use parameterized logging: `log.info("user {} created", id);` — never `log.info("user " + id + " created");`.
- Include context (operation, ids, sanitized state) in error logs. Never log secrets.
- Pick the right level: `TRACE` for fine internals, `DEBUG` for dev troubleshooting, `INFO` for milestones, `WARN` for unexpected-but-recoverable, `ERROR` for failures.

## Concurrency

- Prefer immutable data and stateless services.
- Synchronize only when truly shared mutable state exists, and prefer higher-level constructs (`AtomicX`, `ConcurrentHashMap`, `ReentrantLock`) over raw `synchronized`.
- Don't use `Thread.sleep` for retry — use a dedicated retry library (Resilience4j, Spring Retry).

## Don't

- Don't use `System.out.println` or `e.printStackTrace()`.
- Don't catch raw `Exception` / `Throwable` unless re-thrown with context.
- Don't mix tabs and spaces. 4-space indent.
- Don't use star imports (`import x.*`) — IDE auto-imports each class explicitly.
- Don't use `double` / `float` for money.
- Don't use `Date` / `Calendar` — use `java.time` (`Instant`, `LocalDate`, `OffsetDateTime`).
