# JPA / Hibernate Rules

## Fetching

- Default `@ManyToOne` and `@OneToOne` to **`FetchType.LAZY`**. Override only with a documented reason.
- Solve N+1 with `JOIN FETCH` in a `@Query` or `@EntityGraph`, not by switching to `EAGER`.
- `@OneToMany` / `@ManyToMany` are LAZY by default — leave them that way.
- Avoid `open-in-view=true` in production — it hides lazy-loading bugs and holds connections.

## Queries

- Prefer Spring Data derived names for simple finders (`findByEmail`, `findByUserIdAndStatus`).
- For anything beyond ~3 conditions, write `@Query("...")`. Long derived names are unreadable.
- Use named (`:name`) or positional (`?1`) parameters. **Never** string-concatenate.
- Native queries: use `?1` / `:name` binding. The same no-concatenation rule applies.
- Projections for read-only DTOs: prefer interface-based projections or constructor-expression DTO projections (`SELECT new com.example.dto.UserSummary(u.id, u.email) FROM User u`).
- **No `SELECT *`** in native SQL. Be explicit about columns.

```java
@Query("SELECT new com.example.dto.UserSummary(u.id, u.email) FROM User u WHERE u.status = :status")
List<UserSummary> findSummariesByStatus(@Param("status") UserStatus status);
```

## Entities

- One entity per file.
- Annotate the table name and indexes:
  ```java
  @Entity
  @Table(name = "users", indexes = {
      @Index(name = "idx_users_email", columnList = "email", unique = true)
  })
  ```
- Use `@Column(nullable = false, unique = true)` for constraints **in addition to** the same constraint in the migration.
- Use enums with `@Enumerated(EnumType.STRING)` — never `ORDINAL` (reordering breaks data).
- `@Id` strategy: prefer DB-generated (`@GeneratedValue(strategy = GenerationType.IDENTITY)` or sequences) for new tables, or a natural key when one truly exists.
- Override `equals()` / `hashCode()` based on the business key (email, code) — not the DB-generated id, which is null until persisted.
- Use `@Version` for optimistic locking on entities updated concurrently.

## Auditing

- Use `@CreatedDate` / `@LastModifiedDate` (Spring Data JPA auditing) on entities that need it. Audit who-changed-what via `@CreatedBy` / `@LastModifiedBy` if a security context is available.

## Migrations

- Every schema change → one Flyway file in `src/main/resources/db/migration/V<n>__short_description.sql`.
- **Never** edit a previously-applied migration. Add a new migration that supersedes it.
- Migration files are reviewed alongside the entity changes that need them.
- Add indexes (`CREATE INDEX ...`) and constraints (`NOT NULL`, `UNIQUE`, `FOREIGN KEY`) in the migration, not just in the entity annotations.
- Zero-downtime migrations:
  - Don't rename columns — add new, backfill, drop old in a later release.
  - Don't add `NOT NULL` to existing tables without a default and a backfill.
  - Adding indexes on large tables: use `CREATE INDEX CONCURRENTLY` (PostgreSQL) where possible.
- Test migrations against a copy of production data before release.

## Transactions on the data side

- `@Transactional` lives on services. Repository methods inherit the caller's transaction.
- A repository call with no surrounding transaction will get a single auto-commit transaction — fine for one query, wrong for multi-step writes.
- For batch writes: use `JdbcTemplate.batchUpdate` or JPA batching (`hibernate.jdbc.batch_size`) — don't call `save()` in a tight loop.

## Don't

- Don't use `EAGER` fetch as a workaround for N+1.
- Don't string-concatenate JPQL or SQL — ever.
- Don't expose entities through controllers; map to DTOs.
- Don't edit applied Flyway migrations.
- Don't bypass migrations to fix schema "just this once".
- Don't use `EntityManager` directly outside repository code.
- Don't return lazy proxies in serialized output (causes errors with `open-in-view=false`) — fetch eagerly via `JOIN FETCH` in the query that powers the response.
- Don't forget to add an index when you add a `WHERE` / `JOIN` / `ORDER BY` clause.
