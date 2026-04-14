# Multi-State Tax Calculator — ORM Model Layer

ORM model layer for a multi-state tax calculation system. Java 17, JPA, Hibernate 6.4.4, PostgreSQL, Flyway, HikariCP. No Spring Boot.

## Documentation

- [ORM Model Details](docs/orm-model.md) — entities, relationships, migrations, project structure
- [Setup and Testing Guide](docs/setup-and-testing.md) — setup instructions, test overview, usage examples

## Quick Start

```bash
git clone <repo-url> && cd capstoneproject
cp .env.example .env   # then edit with your PostgreSQL credentials
./gradlew test          # run unit tests (no PostgreSQL needed)
```

## Test Coverage

Code coverage is enforced at **minimum 80%** via JaCoCo. Run `./gradlew -I init-springboot.gradle clean test jacocoTestReport` to generate the report at `build/reports/jacoco/test/html/index.html`.