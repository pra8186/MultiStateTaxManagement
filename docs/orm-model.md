# ORM Model Documentation

## Project Overview

ORM model layer for a multi-state tax calculation system. Java 17, JPA 3.0, Hibernate 6.4.4, PostgreSQL. No Spring Boot. Flyway for schema migrations, HikariCP for connection pooling.

## Tech Stack

- Java 17
- JPA 3.0 (Jakarta Persistence)
- Hibernate 6.4.4.Final
- PostgreSQL
- H2 (in-memory test database)
- HikariCP (connection pooling)
- Flyway 10.10.0 (database migrations)
- Hibernate Validator 8.0.1.Final (Bean Validation)
- dotenv-java 3.0.0 (environment config)
- JUnit 5.10.2
- Gradle

## Project Structure

```
capstoneproject/
├── src/
│   ├── main/
│   │   ├── java/com/capstoneproject/
│   │   │   ├── entity/              → JPA entity classes and enums
│   │   │   └── util/
│   │   │       ├── JpaUtil.java     → Singleton EntityManagerFactory, loads credentials from .env
│   │   │       └── FlywayUtil.java  → Flyway migrate/clean/info operations
│   │   └── resources/
│   │       ├── META-INF/
│   │       │   └── persistence.xml  → JPA and Hibernate configuration (PostgreSQL, HikariCP)
│   │       └── db/migration/        → Flyway SQL migration files (V1 through V12)
│   └── test/
│       ├── java/com/capstoneproject/
│       │   ├── entity/              → Entity unit tests and EntityTestBase
│       │   ├── integration/         → Schema validation tests (PostgreSQL)
│       │   └── util/                → JpaUtil tests with TestJpaUtil helper
│       └── resources/
│           └── META-INF/
│               └── persistence.xml  → Test persistence config (H2 in-memory)
├── docs/                            → Project documentation
├── build.gradle                     → Gradle build config and dependencies
├── settings.gradle                  → Gradle project name
├── .env                             → Database credentials (not committed)
├── .env.example                     → Template for .env
└── .gitignore                       → Git ignore rules
```

## Entity Overview

| Entity | Table | Description |
|---|---|---|
| `State` | `states` | US state codes and names (base lookup table) |
| `User` | `users` | Registered users with encrypted credentials |
| `UserRelationship` | `user_relationships` | Relationships between users (e.g., spouse) linked by user_id |
| `TaxProfile` | `tax_profiles` | A user's tax filing profile for a given year |
| `WorkDayEntry` | `work_day_entries` | Days worked in a specific state with income earned |
| `StateTaxRule` | `state_tax_rules` | State-level tax rules (bracket type, thresholds, exemptions) |
| `StateTaxBracket` | `state_tax_brackets` | Income brackets and rates for state taxes |
| `StateStandardDeduction` | `state_standard_deductions` | Standard deduction amounts by state, year, and filing status |
| `ReciprocityAgreement` | `reciprocity_agreements` | Tax credit agreements between two states |
| `FederalTaxBracket` | `federal_tax_brackets` | Federal income tax brackets and rates |

### Enums

| Enum | Values | Used by |
|---|---|---|
| `FilingStatus` | `SINGLE`, `MFJ`, `MFS`, `HOH` | TaxProfile, StateTaxBracket, StateStandardDeduction, FederalTaxBracket |
| `WorkType` | `REMOTE`, `ONSITE`, `CONFERENCE`, `RELOCATION` | WorkDayEntry |
| `BracketType` | `FLAT`, `MARGINAL`, `NONE` | StateTaxRule |
| `CreditType` | `FULL`, `PARTIAL` | ReciprocityAgreement |

## Entity Relationships

```
State
 ├── TaxProfile.homeState        (ManyToOne)
 ├── WorkDayEntry.state          (ManyToOne)
 ├── StateTaxRule.state          (ManyToOne)
 ├── StateTaxBracket.state       (ManyToOne)
 ├── StateStandardDeduction.state (ManyToOne)
 ├── ReciprocityAgreement.state1 (ManyToOne)
 └── ReciprocityAgreement.state2 (ManyToOne)

User
 ├── TaxProfile.user             (ManyToOne)
 ├── UserRelationship.user       (ManyToOne)
 └── UserRelationship.partner    (ManyToOne, nullable)

TaxProfile
 └── WorkDayEntry.taxProfile     (ManyToOne)

FederalTaxBracket                (no foreign keys — standalone)
```

- All relationships are `@ManyToOne` unidirectional (child references parent, no `@OneToMany` on parent)
- All foreign keys use `ON DELETE RESTRICT` — this is append-only financial data, parent records cannot be deleted while children exist

## Database Migrations

Flyway migration files in `src/main/resources/db/migration/`:

| File | Description |
|---|---|
| `V1__create_states_table.sql` | States lookup table, VARCHAR(2) primary key |
| `V2__create_users_table.sql` | Users with unique email/SSN, auto-generated UUID, timestamps |
| `V3__create_user_relationships_table.sql` | User relationships (original schema with email-based FKs, superseded by V12) |
| `V4__create_tax_profiles_table.sql` | Tax profiles with FK to users/states, CHECK on filing_status, unique (user_id, tax_year) |
| `V5__create_work_day_entries_table.sql` | Work day entries with FK to tax_profiles/states, CHECK on income/work_type |
| `V6__create_state_tax_rules_table.sql` | State tax rules with FK to states, CHECK on bracket_type, unique (state_code, tax_year) |
| `V7__create_state_tax_brackets_table.sql` | State tax brackets with FK to states, CHECK on filing_status |
| `V8__create_state_standard_deductions_table.sql` | Standard deductions with FK to states, unique (state_code, tax_year, filing_status) |
| `V9__create_reciprocity_agreements_table.sql` | Reciprocity agreements with two FKs to states, unique (state1, state2) |
| `V10__create_federal_tax_brackets_table.sql` | Federal tax brackets, CHECK on filing_status, no foreign keys |
| `V11__alter_state_tax_rules_dependent_exemption_to_decimal.sql` | Alter dependent_exemption from REAL to DECIMAL |
| `V12__alter_user_relationships_to_user_id.sql` | Change user_relationships FKs from email-based to user_id-based |

- Migrations run automatically in integration tests via `FlywayUtil.clean()` + `FlywayUtil.migrate()`
- For programmatic use: call `FlywayUtil.migrate()` at application startup