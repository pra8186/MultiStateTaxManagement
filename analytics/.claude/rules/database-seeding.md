# Database Rules (psycopg)

Applies to seeders, ETL scripts, and any psycopg-based data access.

## SQL safety (non-negotiable)

- **Always parameterize.** Use `%s` placeholders and pass values as a tuple:
  ```python
  cur.execute(
      "INSERT INTO users (email, password_hash) VALUES (%s, %s)",
      (email, password_hash),
  )
  ```
- **Never** build SQL with `+`, `%`, or f-strings:
  ```python
  # FORBIDDEN
  cur.execute(f"INSERT INTO users (email) VALUES ('{email}')")
  cur.execute("INSERT INTO users (email) VALUES ('" + email + "')")
  ```
- For dynamic identifiers (table or column names) use `psycopg2.sql.Identifier`. Never interpolate raw user input as an identifier.
- Always include a `WHERE` on `UPDATE` / `DELETE`. A bare `DELETE FROM users` is a BLOCKER.
- Use `ON CONFLICT` clauses explicitly — don't rely on swallowing `IntegrityError`.

## Connections

- One connection per script run is fine for short-lived seeders. Open at the start, close at the end:
  ```python
  conn = psycopg2.connect(...)
  try:
      with conn:                      # transaction; commits on success, rolls back on exception
          with conn.cursor() as cur:  # closes cursor automatically
              ...
  finally:
      conn.close()
  ```
- Don't open a connection inside a loop.
- Long-running services / web apps must use a pool (`psycopg2.pool`, `psycopg_pool`, SQLAlchemy pool).
- Set sensible timeouts: `connect_timeout`, `options="-c statement_timeout=30000"` (ms).

## Cursors

- Use `with conn.cursor() as cur:` so the cursor is always closed.
- Use `cur.executemany(sql, list_of_tuples)` or `psycopg2.extras.execute_values` for bulk inserts.
- Use `RealDictCursor` only when you actually need dict rows; tuple is faster.

## Transactions

- `with conn:` opens a transaction; the block commits on success, rolls back on any exception.
- Don't mix manual `conn.commit()` / `conn.rollback()` with the `with conn:` pattern in the same flow.
- For multi-step ETL, keep the transaction scoped to one logical unit — don't wrap the entire script in a single transaction unless you mean to.

## Idempotency

- Seeders / ETL should be safe to run multiple times. Use `INSERT ... ON CONFLICT DO NOTHING` (or `DO UPDATE SET`) or pre-check existence:
  ```sql
  INSERT INTO ref_data (code, name) VALUES (%s, %s) ON CONFLICT (code) DO NOTHING
  ```
- Don't truncate tables silently as part of a seed unless the script's job is *specifically* to reset, and it's gated by a flag.

## Configuration

- Counts (number of rows, batch size) come from env vars or CLI args:
  ```python
  ROW_COUNT = int(os.getenv("SEED_ROW_COUNT", "100"))
  ```
- Connection params from env vars (loaded via `python-dotenv` from a known location):
  ```python
  from pathlib import Path
  from dotenv import load_dotenv

  load_dotenv(dotenv_path=Path(__file__).resolve().parents[2] / ".env")
  ```
- Never hardcode credentials.
- Validate required env vars at script start; fail fast.

## Logging

- Use the `logging` module. Set up once per script:
  ```python
  logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(name)s: %(message)s")
  logger = logging.getLogger(__name__)
  ```
- Log: connection success (host only, no password), batch progress, summary counts on completion.
- Log errors with context (operation, batch index, input id) before re-raising.
- Use `logger.exception(...)` inside `except` blocks to capture stack traces.

## Errors

- Catch `psycopg2.IntegrityError` for constraint violations, `psycopg2.OperationalError` for connection issues, then `psycopg2.Error` for everything else.
- Don't catch `Exception` and continue.
- Don't catch and `print` — log it (or re-raise if the caller should know).
- Use `raise X from e` to preserve cause chains.

## Performance

- For >1000-row inserts use `executemany` or `psycopg2.extras.execute_values` (significantly faster than per-row `execute`).
- For very large loads, prefer `COPY` (`cur.copy_expert(...)`) over `INSERT`.
- Disable autocommit for batch inserts (psycopg2's default is autocommit off; verify if you change it).
- Add indexes only **after** bulk insert if seeding a fresh schema; otherwise leave indexes in place.
- Set `statement_timeout` for ad-hoc queries to avoid runaway scans.

## Don't

- Don't build SQL with f-strings or `+`.
- Don't open a connection per row / per loop iteration.
- Don't leave a cursor or connection unclosed.
- Don't catch `Exception` and silently continue.
- Don't hardcode counts, hosts, passwords, or schema names.
- Don't print SQL strings that contain bound values to the log (you may leak PII or secrets).
- Don't disable SSL in production (`sslmode=disable`).
