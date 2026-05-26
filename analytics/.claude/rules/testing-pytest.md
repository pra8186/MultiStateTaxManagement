# Pytest Rules

## What to test

- Every public function has at least one test.
- Coverage gate: **≥80%**.
- Cover happy path, edge cases (None, empty, boundary), error paths, negative cases.

## File / function naming

- Test files: `test_<module>.py` in `analytics/tests/`, mirroring the source layout.
- Test classes: `Test<SubjectUnderTest>` (e.g. `TestGenerateRecord`).
- Test functions: `test_<unit>_<condition>_<expected>`:
  - `test_generate_record_with_invalid_input_raises`
  - `test_generate_record_returns_dataclass_with_required_fields`
  - `test_log_summary_logs_counts_for_each_category`

## Structure

- Arrange / Act / Assert. Use blank lines or comments to separate the three sections.
- One assertion concept per test. Multiple `assert` lines verifying the same outcome are fine; multiple unrelated outcomes split into separate tests.
- Prefer `pytest.raises(SpecificException, match="...")` over a bare `pytest.raises(Exception)`.

## Fixtures

- Use `@pytest.fixture` for shared setup:
  ```python
  @pytest.fixture
  def mock_conn(monkeypatch):
      conn = MagicMock()
      monkeypatch.setattr("psycopg2.connect", lambda *a, **kw: conn)
      return conn
  ```
- Scope (`function` default, `module`, `session`) — pick the narrowest that works. `function` for anything mutable.
- Put truly shared fixtures in `tests/conftest.py`.
- Use `tmp_path` / `tmp_path_factory` for filesystem tests, never `/tmp` directly.

## Mocking

- Mock the **DB**: patch `psycopg2.connect` so unit tests don't need a real database.
- Mock external HTTP, file I/O, and randomness (e.g., `Faker.seed(0)`) to keep tests deterministic.
- Don't mock the function under test.
- Don't over-mock — if a real value type is easy to construct, use it.
- Patch where the symbol is **looked up**, not where it's defined: `monkeypatch.setattr("mymodule.psycopg2.connect", ...)`.

## Markers

- Tag integration tests that need a live database: `@pytest.mark.integration`. Register the marker in `pyproject.toml` or `pytest.ini` to silence warnings:
  ```ini
  [tool.pytest.ini_options]
  markers = ["integration: tests that require a live database"]
  ```
- Run only unit tests: `pytest -m "not integration"`. Run integration: `pytest -m integration`.
- Use `@pytest.mark.parametrize` to dedupe repetitive cases:
  ```python
  @pytest.mark.parametrize("input,expected", [(0, 0), (1, 1), (5, 5)])
  def test_identity(input, expected):
      assert identity(input) == expected
  ```

## Anti-patterns

- `time.sleep(...)` in tests — refactor to remove the timing dependency.
- Tests with no `assert`.
- Tests that catch exceptions broadly to make them green.
- Tests that share mutable module-level state without cleanup.
- Tests that depend on test execution order.
- Tests that hit a real database without `@pytest.mark.integration`.
- Snapshot-style tests for unstable output (random data, timestamps).
- Tests that depend on the wall clock without freezing time.

## Determinism

- Seed any RNG / faker at the start of each test that uses random data.
- Freeze time with `freezegun` (or `monkeypatch` of `datetime`) when tests assert on timestamps.
- Reset env-var changes with `monkeypatch.setenv` / `delenv` (auto-cleaned).

## Don't

- Don't ship `pytest.skip` without a reason and ticket.
- Don't write a test that always passes.
- Don't use `assert True` or `assert 1 == 1`.
- Don't run real DB writes from a unit test.
- Don't print debug output from tests — use `logging` if you must, and keep the test silent.
- Don't import from your tests in non-test code.
