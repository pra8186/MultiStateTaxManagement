# Spring Boot Rules

## Dependency injection

- **Constructor injection only.** No `@Autowired` on fields, no setter injection.
- Make injected dependencies `final`.
- One constructor → Spring auto-wires it without `@Autowired`.

```java
@Service
public class OrderService {
    private final OrderRepository orderRepository;
    private final PaymentClient paymentClient;

    public OrderService(OrderRepository orderRepository, PaymentClient paymentClient) {
        this.orderRepository = orderRepository;
        this.paymentClient = paymentClient;
    }
}
```

## Layering

- `@RestController` → parse request, validate, call service, return response. **No business logic.**
- `@Service` → business logic. Calls repositories. Owns the `@Transactional` boundary.
- Repository (Spring Data JPA `interface`) → DB access. No business logic.
- DTOs flow over HTTP; entities never do.

## Transactions

- `@Transactional` on **service methods**, not controllers, not repositories.
- Read-only queries: `@Transactional(readOnly = true)`.
- Multi-step writes share a single `@Transactional`. Splitting into multiple service calls means multiple transactions — verify that's what you intended.
- Don't catch a `RuntimeException` inside a `@Transactional` method and swallow it — Spring's rollback won't trigger.
- Be intentional about `propagation` and `isolation` — do not change defaults without a documented reason.

## Validation

- `@Valid @RequestBody MyDto dto` on the controller method to trigger bean-validation.
- DTO fields use `@NotNull`, `@NotBlank`, `@Email`, `@Size`, `@Pattern`, etc.
- Custom validators live alongside DTOs (e.g. `dto/validation/`).
- `@Valid` on path / query params: annotate the controller class with `@Validated` and put constraints directly on parameters.

## Configuration

- Read config via `@Value("${prop.name}")` or `@ConfigurationProperties`.
- No hardcoded URLs, ports, timeouts, file paths in code.
- Profile-specific config: `application-<profile>.properties` (e.g., `application-test.properties`, `application-prod.properties`).
- Externalize secrets through environment variables / secret manager — never commit them.

## REST conventions

- URL paths: lowercase, kebab-case (`/api/v1/order-items`).
- HTTP methods used semantically: `GET` (idempotent read), `POST` (create), `PUT` (full replace), `PATCH` (partial), `DELETE`.
- Return `ResponseEntity<T>` with explicit status (`ResponseEntity.created(uri).body(...)`, `ResponseEntity.noContent().build()`).
- Pagination on list endpoints: accept `Pageable`, return `Page<T>` (or a DTO wrapping `Page`).
- Version your API (`/api/v1/...`) when the contract is consumed by external clients.

## Exceptions

- Domain exceptions in `exception/` extend a base `AppException` (or similar) so a single `@RestControllerAdvice` can map them.
- Single `@RestControllerAdvice` class maps each exception type to an HTTP status + sanitized JSON body.
- Never let a stack trace reach the client.
- Include a correlation/request id in error responses for tracing.

## Observability

- Log every external call (DB query at debug, HTTP at info on failure) with sanitized context.
- Use SLF4J parameterized logging (`log.info("user {} created", id)`) — never string concatenation.
- Health checks (`/actuator/health`) and metrics (`/actuator/metrics`) exposed only to internal traffic.
- Add a request id (`MDC`) so logs can be traced across a request lifecycle.

## Don't

- Don't put business logic in controllers.
- Don't put SQL / `EntityManager` calls in services.
- Don't field-inject (`@Autowired` on fields).
- Don't catch and swallow exceptions inside `@Transactional`.
- Don't return entities directly from controllers.
- Don't disable Actuator security in production.
