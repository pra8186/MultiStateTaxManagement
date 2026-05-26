# Setup and Testing Guide

## Tests Overview

The project uses a two-tier testing strategy:

### Entity Integration Tests (H2 in-memory)

Run against H2 with `create-drop` schema. No PostgreSQL needed. Cover:

- CRUD operations (create, read, update, delete)
- Relationship navigation (`@ManyToOne` references)
- NOT NULL and unique constraint enforcement
- Enum mapping for all 4 enums (FilingStatus, WorkType, BracketType, CreditType)
- ON DELETE RESTRICT behavior (parent deletion blocked when children exist)

### Schema Integration Tests (PostgreSQL)

Run against a real PostgreSQL database. Cover:

- Flyway migration execution (all 12 migration files)
- Hibernate schema validation (entities match Flyway-created tables)
- HikariCP connection pool verification
- Entity-to-table mapping (all 10 entities queryable)

### Test Classes

| Class | What it covers |
|---|---|
| `StateTest` | CRUD, null constraints, duplicate PK |
| `UserTest` | CRUD, null constraints, unique email/SSN, createdAt, @Email validation |
| `UserRelationshipTest` | CRUD, nullable partner, user reference, createdAt |
| `TaxProfileTest` | CRUD, relationships to User/State, unique (user_id, tax_year), all FilingStatus values |
| `WorkDayEntryTest` | CRUD, relationships to TaxProfile/State, all WorkType values, null constraints |
| `StateTaxRuleTest` | CRUD, relationship to State, all BracketType values, nullable threshold, unique (state, year), BigDecimal dependentExemption |
| `StateTaxBracketTest` | CRUD, relationship to State, FilingStatus mapping, null constraints |
| `StateStandardDeductionTest` | CRUD, relationship to State, unique (state, year, status) |
| `ReciprocityAgreementTest` | CRUD, both State relationships, CreditType mapping, unique state pair, reversed pair allowed |
| `FederalTaxBracketTest` | CRUD, FilingStatus mapping, null constraints |
| `DeletionBehaviorTest` | ON DELETE RESTRICT for all 9 FK relationships + successful deletion when no children |
| `JpaUtilTest` | EntityManager creation, multiple instances, shutdown behavior |
| `SchemaValidationTest` | Flyway migration, Hibernate validation, HikariCP, entity-table mapping (PostgreSQL) |

## Setup Instructions

### Prerequisites

- **Java 17** (`java -version`)
- **PostgreSQL** installed and running
- **Git**

### Steps

1. **Clone the repo:**
   ```bash
   git clone <repo-url>
   cd capstoneproject
   ```

2. **Create `.env` file** in project root (copy from `.env.example`):
   ```
   DB_URL=jdbc:postgresql://localhost:5432/capstoneproject
   DB_USER=your_db_username
   DB_PASSWORD=your_db_password
   ```
   > If installed via Homebrew on Mac, username is likely your Mac username and password may be empty.

3. **Create the database:**
   ```bash
   psql -d postgres -c "CREATE DATABASE capstoneproject;"
   ```

4. **Build:**
   ```bash
   cd backend && ./gradlew clean build
   ```

5. **Run unit tests** (no PostgreSQL needed):
   ```bash
   cd backend && ./gradlew test
   ```

6. **Run integration tests** (needs PostgreSQL):
   ```bash
   cd backend && ./gradlew integrationTest
   ```

7. **Run all tests:**
   ```bash
   cd backend && ./gradlew test integrationTest
   ```

## How to Use the ORM

Get an `EntityManager` from `JpaUtil`:

```java
import com.capstoneproject.util.JpaUtil;
import com.capstoneproject.entity.State;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

// Persist
EntityManager em = JpaUtil.getEntityManager();
EntityTransaction tx = em.getTransaction();
try {
    tx.begin();
    em.persist(new State("CA", "California"));
    tx.commit();
} catch (Exception e) {
    if (tx.isActive()) tx.rollback();
    throw e;
} finally {
    em.close();
}

// Query
EntityManager em = JpaUtil.getEntityManager();
try {
    State state = em.find(State.class, "CA");
} finally {
    em.close();
}

// Shutdown on application exit
JpaUtil.shutdown();
```

### Architecture guidance

- Build a **DAO layer** on top of `JpaUtil` — one DAO class per entity
- **Service layer** calls DAOs for business logic
- **Controllers** call services for HTTP request handling
- Never call `JpaUtil` directly from controllers

## Environment Variables

| Variable | Description |
|---|---|
| `DB_URL` | JDBC connection URL (e.g., `jdbc:postgresql://localhost:5432/capstoneproject`) |
| `DB_USER` | PostgreSQL username |
| `DB_PASSWORD` | PostgreSQL password |