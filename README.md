# Multi-State Tax Calculator (Capstone)

Monorepo for a multi-state tax-compliance application. Three modules, each independently runnable, sharing one repo-root `.env`.

```
capstoneproject/
├── backend/      Java 17 · Spring Boot 3.4 · JPA/Hibernate · PostgreSQL · Flyway
├── frontend/     Vite · React 18 · TypeScript · Tailwind · TanStack Query
├── analytics/    Python 3.11 · psycopg2 · Faker · pytest
├── docs/         project-wide documentation
├── .env          single source of truth (gitignored — copy from .env.example)
└── .env.example  consolidated example for all three modules
```

Each module has its own `CLAUDE.md` (coding standards), `.claude/commands/code-review.md` (domain-specific reviewer), and `.claude/rules/` (focused stack guidance).

---

## One-time setup

```bash
git clone <repo-url> && cd capstoneproject
cp .env.example .env       # fill in real values
```

Each module reads from this single `.env`:
- **backend** — via `spring-dotenv` (`spring.config.import=optional:dotenv:../.env` in `application.properties`)
- **frontend** — via Vite (`envDir: '..'` in `vite.config.ts`); only `VITE_*` vars reach the client
- **analytics** — via `python-dotenv` (`load_dotenv(repo_root / ".env")` in each script)

---

## Backend (`backend/`)

Java 17, Spring Boot 3.4, JPA/Hibernate, PostgreSQL via Flyway + HikariCP.

```bash
cd backend
./gradlew test            # unit tests (H2 in-memory; no PostgreSQL needed)
./gradlew integrationTest # integration tests (requires PostgreSQL)
./gradlew bootRun         # start the API on $APP_PORT (default 8080)
```

Coverage gate: **≥80%** (JaCoCo). See `backend/CLAUDE.md` for layered architecture, JPA/Hibernate rules, and error-handling standards.

---

## Frontend (`frontend/`)

Vite + React 18 + TypeScript (strict), Tailwind, TanStack Query. Connects to the backend at `VITE_API_BASE_URL`.

```bash
cd frontend
npm install
npm run dev               # Vite dev server with HMR
npm run lint              # ESLint, zero warnings allowed
npm run test              # Vitest + RTL
npm run build             # production build (tsc + vite build)
```

Auth uses httpOnly cookies (`withCredentials: true`). See `frontend/CLAUDE.md` for component, hook, API-client, and Tailwind rules.

---

## Analytics (`analytics/`)

Python 3.11 data tooling — currently a PostgreSQL seeder, with room for ETL and analysis scripts.

```bash
cd analytics
python -m venv venv && source venv/bin/activate
pip install -r requirements.txt
python seeder/seed_data.py     # seed the configured DB
pytest tests/ -v                # run tests
```

Coverage gate: **≥80%**. See `analytics/CLAUDE.md` for SQL safety, logging, and pytest standards.

---

## Documentation

- [`docs/orm-model.md`](docs/orm-model.md) — entities, relationships, migrations
- [`docs/setup-and-testing.md`](docs/setup-and-testing.md) — detailed setup + test reference
- [`backend/CLAUDE.md`](backend/CLAUDE.md), [`frontend/CLAUDE.md`](frontend/CLAUDE.md), [`analytics/CLAUDE.md`](analytics/CLAUDE.md) — per-module coding standards

---

## Workflow

- Branches: `<type>/<description>` (`feature/`, `fix/`, `hotfix/`, `chore/`, `refactor/`, `test/`, `docs/`).
- Atomic commits with conventional prefixes (`feat:`, `fix:`, `chore:`, …).
- PRs include: code, tests, doc updates if behavior changed.
- Each module runs its own `/code-review` command from its folder for a domain-specific audit.
