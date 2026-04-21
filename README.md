# Multi-State Tax Calculator — ORM Model Layer

ORM model layer for a multi-state tax calculation system. Java 17, JPA, Hibernate 6.4.4, PostgreSQL, Flyway, HikariCP. No Spring Boot.

## Documentation

- [ORM Model Details](docs/orm-model.md) — entities, relationships, migrations, project structure
- [Setup and Testing Guide](docs/setup-and-testing.md) — setup instructions, test overview, usage examples

## Quick Start

```bash
git clone <repo-url> && cd capstoneproject
cp .env.example .env   # then edit with your PostgreSQL credentials
./gradlew test         # run unit tests (no PostgreSQL needed)
```

---

## Multi-State Tax Calculator — Data Seeder Layer

### Quick Commands

**Run Data Seeder:**
```bash
cd multistate-tax-seeder
source venv/bin/activate
python seeder/seed_data.py
```

**Run Tests:**
```bash
pytest tests/test_seed_data.py -v
```

**Python Version:** `3.11.15`

**Test Coverage:** `24 tests passing ✅`
Classes: TestInit, TestGenerateUser, TestGenerateWorkEntries, TestConnection, TestLogSummary

./gradlew test          # run unit tests (no PostgreSQL needed)
```

## Test Coverage

Code coverage is greater than **80%**, enforced via JaCoCo.

