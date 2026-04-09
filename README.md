# Multi-State Tax Calculator — ORM Model Layer

ORM model layer for a multi-state tax calculation system. Built with Java 17, JPA, Hibernate, and PostgreSQL. No Spring Boot — pure JPA with a standalone `EntityManagerFactory`.

## Tech Stack

- Java 17
- JPA 3.0 (Jakarta Persistence)
- Hibernate 6.x (JPA implementation)
- PostgreSQL (database)
- HikariCP (connection pooling)
- dotenv-java (environment configuration)

## Project Structure

```
src/main/java/com/capstoneproject/
├── entity/              → JPA entity classes mapped to database tables
└── util/                → JpaUtil singleton for EntityManager access

src/main/resources/
└── META-INF/
    └── persistence.xml  → JPA and Hibernate configuration

.env                     → Database credentials (not committed to git)
.env.example             → Template for .env
pom.xml                  → Maven dependencies and build config
```

## Prerequisites

- **Java 17** installed (`java -version` to verify)
- **Maven** installed (`mvn -version` to verify)
- **PostgreSQL** installed and running

## Setup Instructions

1. Clone the repo:
   ```bash
   git clone <repo-url>
   cd capstoneproject
   ```

2. Create a PostgreSQL database:
   ```sql
   CREATE DATABASE capstoneproject;
   ```

3. Create a `.env` file in the project root:
   ```
   DB_URL=jdbc:postgresql://localhost:5432/capstoneproject
   DB_USER=your_username
   DB_PASSWORD=your_password
   ```

4. Build the project:
   ```bash
   mvn clean install
   ```

## Entity Overview

| Entity | Table | Description |
|---|---|---|
| `State` | `states` | US state codes and names (base lookup table) |
| `User` | `users` | Registered users with encrypted credentials |
| `UserRelationship` | `user_relationships` | Relationships between users (e.g., spouse) linked by email |
| `TaxProfile` | `tax_profiles` | A user's tax filing profile for a given year |
| `WorkDayEntry` | `work_day_entries` | Days worked in a specific state with income earned |
| `StateTaxRule` | `state_tax_rules` | State-level tax rules (bracket type, thresholds, exemptions) |
| `StateTaxBracket` | `state_tax_brackets` | Income brackets and rates for state taxes |
| `StateStandardDeduction` | `state_standard_deductions` | Standard deduction amounts by state, year, and filing status |
| `ReciprocityAgreement` | `reciprocity_agreements` | Tax credit agreements between two states |
| `FederalTaxBracket` | `federal_tax_brackets` | Federal income tax brackets and rates |

## How to Use the ORM

Get an `EntityManager` from `JpaUtil` to perform database operations:

```java
import com.capstoneproject.util.JpaUtil;
import com.capstoneproject.entity.State;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

// Persist a new entity
EntityManager em = JpaUtil.getEntityManager();
EntityTransaction tx = em.getTransaction();
try {
    tx.begin();
    State state = new State("CA", "California");
    em.persist(state);
    tx.commit();
} catch (Exception e) {
    if (tx.isActive()) {
        tx.rollback();
    }
    throw e;
} finally {
    em.close();
}

// Find an entity by primary key
EntityManager em = JpaUtil.getEntityManager();
try {
    State state = em.find(State.class, "CA");
} finally {
    em.close();
}

// Shut down the factory when the application exits
JpaUtil.shutdown();
```

For organized database access, create a DAO layer on top of `JpaUtil`. Each entity should have its own DAO class:

```java
public class StateDao {
    public State findByCode(String stateCode) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.find(State.class, stateCode);
        } finally {
            em.close();
        }
    }
}
```

## Environment Variables

| Variable | Description |
|---|---|
| `DB_URL` | JDBC connection URL (e.g., `jdbc:postgresql://localhost:5432/capstoneproject`) |
| `DB_USER` | PostgreSQL username |
| `DB_PASSWORD` | PostgreSQL password |