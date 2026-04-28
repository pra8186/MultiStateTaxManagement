# Analytics — Coding Standards (Python)

This file governs the **analytics** module only. Detailed rules in `.claude/rules/` extend these standards.

Stack: **Python 3.11+, psycopg2 (or psycopg3), python-dotenv, pytest, pytest-cov**.

---

## Folder layout

```
analytics/
├── seeder/         # data seeding scripts
├── etl/            # extract / transform / load scripts
├── analysis/       # reporting, notebooks, ad-hoc queries
├── lib/            # shared helpers (DB connection, config, logging setup)
└── tests/          # pytest tests mirroring source structure
```

- One module per file. No bundling unrelated functions.
- Tests mirror source: `seeder/foo.py` ↔ `tests/test_foo.py`.

## Python rules

- **Type hints on every function signature** (parameters + return type). Use `from __future__ import annotations` if needed for forward refs.
- PEP 8: 4-space indent, `snake_case` functions/variables, `PascalCase` classes, `UPPER_SNAKE` constants.
- Use **dataclasses** (`@dataclass`) for structured records. No bare dicts as ad-hoc structs across function boundaries.
- f-strings for messages — but **never** for SQL.
- No mutable default arguments (`def f(x=[])` → `def f(x=None)`).
- No wildcard imports (`from x import *`).
- No bare `except:` — catch the specific exception type.
- No `global` keyword for mutable state.
- No `eval` / `exec`.
- Run `ruff` / `black` / `mypy` (or your team's chosen tools) — keep the tree clean.

## Logging

- Use the `logging` module. **Never** `print()` in production code.
- Standard setup pattern:
  ```python
  logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(name)s: %(message)s")
  logger = logging.getLogger(__name__)
  ```
- Log at the right level: `DEBUG` for verbose internals, `INFO` for milestones, `WARNING` for unexpected-but-recoverable, `ERROR` for failures, `CRITICAL` for service-down conditions.
- Always log with context: what operation, what input (no secrets), what state.
- Use `logger.exception(...)` inside `except` blocks — captures the stack trace.

## Database (psycopg)

- **Parameterize every SQL statement** with `cursor.execute(sql, (params,))`. Use `%s` placeholders. **Never** f-string or `%`-format SQL. Zero exceptions.
- Use `with conn:` and `with conn.cursor() as cur:` so transactions and resources clean up automatically.
- One connection per script run is fine for short-lived seeders. Long-running services must use a connection pool.
- Wrap connection setup in try-except; log connection failures with the host (no password).
- Seeders must be **idempotent** where possible — `INSERT ... ON CONFLICT DO NOTHING` or check-before-insert.
- Configurable counts (number of rows, batch sizes) via env vars or CLI args — never hardcoded magic numbers.
- For dynamic identifiers (table/column names) use `psycopg2.sql.Identifier`. Never interpolate user input as an identifier.
- Always include a `WHERE` on `UPDATE` / `DELETE`. A bare `DELETE FROM table` is a BLOCKER.

## Configuration & secrets

- Read every env var via `os.getenv("KEY")` after `load_dotenv`. Never hardcode.
- Locate the dotenv file via a stable path (typically the repo root):
  ```python
  load_dotenv(dotenv_path=Path(__file__).resolve().parents[2] / ".env")
  ```
- Never log: passwords, encryption keys, full PII (SSNs, credit cards), bcrypt/scrypt hashes, API tokens.
- Don't commit `.env` (already in root `.gitignore`).
- Validate required env vars at script start; fail fast with a clear message.

## Error handling

- Wrap DB connections, cursor execution, file I/O, HTTP, and parsing in try-except.
- Catch the specific subclass first (`psycopg2.IntegrityError`, `psycopg2.OperationalError`) before broader `psycopg2.Error` / `Exception`.
- Always close connections / cursors — prefer `with` over manual `try/finally`.
- Re-raise after logging if the caller needs to know; otherwise return a result object or raise a domain-specific exception.
- Custom exception classes (`SeedingError`, `ConfigError`, `IngestError`) for domain failures — not bare `Exception("...")`.
- Empty `except` blocks are forbidden.

## Testing

- Every public function has at least one test. Coverage gate: **≥80%**.
- Use **fixtures** (`@pytest.fixture`) for shared setup (mock connections, sample data).
- Mock the DB: patch `psycopg2.connect` so unit tests don't need a real database.
- Tag tests that need a real PostgreSQL with `@pytest.mark.integration`. Register the marker in `pyproject.toml` / `pytest.ini`.
- Test names: `test_<unit>_<condition>_<expected>` (e.g. `test_generate_record_with_invalid_input_raises`).
- Cover happy path, edge cases (None, empty, boundary), error paths, negative tests.
- Group related tests in a `Test<ClassUnderTest>` class for readability.

## Don't

- Don't `print()` in production code.
- Don't build SQL strings with `+`, `%`, or f-strings.
- Don't open a DB connection inside a loop — open once, reuse, close.
- Don't catch `Exception` and continue silently.
- Don't commit generated outputs (CSVs, plots, dumps, notebooks with sensitive data) — use `.gitignore`.
- Don't add new dependencies without updating `requirements.txt` (or `pyproject.toml`) with a pinned version.
- Don't hardcode counts, hosts, passwords, or schema names.
