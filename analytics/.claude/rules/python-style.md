# Python Style Rules

## PEP 8 baseline

- 4-space indent. No tabs.
- Line length: ≤100 chars (PEP 8 allows 79; project relaxes to 100).
- Two blank lines between top-level definitions, one between methods.

## Naming

- `snake_case` for functions, variables, modules.
- `PascalCase` for classes.
- `UPPER_SNAKE_CASE` for constants.
- Test files: `test_<module>.py`. Test functions: `test_<unit>_<condition>_<expected>`.
- Private helpers: leading underscore (`_helper`). Don't use double-underscore name mangling unless you understand it.

## Type hints

- **Every function signature has type hints** on parameters and return type:
  ```python
  def generate_record(source: str, count: int) -> list[Record]:
      ...
  ```
- Use built-in generics (`list[int]`, `dict[str, Any]`) on Python 3.9+.
- `Optional[T]` for nullable values, or `T | None` (3.10+).
- Forward references: `from __future__ import annotations` if needed for self-referential or not-yet-defined types.
- Run `mypy` (or `pyright`) and treat errors as build failures.

## Dataclasses over dicts

- Use `@dataclass` (or `@dataclass(frozen=True)`) for structured records:
  ```python
  from dataclasses import dataclass

  @dataclass(frozen=True)
  class Entry:
      id: int
      label: str
      value: float
  ```
- Don't use plain `dict` as an ad-hoc struct in code that crosses function boundaries.
- Use `pydantic` (or `attrs`) when you need validation at construction time.

## Strings

- f-strings for messages and logs.
- **f-strings are forbidden for SQL.** Always parameterize with `%s` placeholders. (See `database-seeding.md`.)
- Multi-line SQL: triple-quoted string + `textwrap.dedent` if indentation matters.

## Mutable defaults

- Never. `def f(x=[])` is broken — mutates across calls.
- Use `None` and assign inside:
  ```python
  def f(x: list[int] | None = None) -> None:
      x = x if x is not None else []
  ```

## Imports

- Group: stdlib → third-party → local. Blank line between groups.
- No wildcard imports (`from x import *`).
- No unused imports (your linter will catch them; treat as an error).
- Sort imports with `isort` / `ruff`.

## Functions and methods

- Single responsibility. ≤30 lines target. Split if longer.
- ≤3 parameters; bundle into a `@dataclass` above that.
- Prefer early returns over deep nesting.
- Don't return mixed types from one function (`int | str`) unless the union is the actual contract.
- Use keyword-only arguments (`*,`) for booleans and other "magic" parameters.

## Exceptions

- Catch specific exceptions, not bare `except:`.
- Define custom exception classes for domain failures: `class SeedingError(Exception): ...`.
- Always include context in the error: what operation, what input (no secrets), what state.
- Use `raise X from e` to preserve the cause chain.

## Concurrency

- Prefer `concurrent.futures.ThreadPoolExecutor` for I/O parallelism, `ProcessPoolExecutor` / `multiprocessing` for CPU-bound.
- Use `asyncio` only when the rest of the stack is async. Don't mix sync and async without `run_in_executor`.
- Always set timeouts on network calls (`requests.get(url, timeout=N)`, `httpx.get(..., timeout=N)`).

## OOP guidelines

- Prefer functions for stateless work. Reach for classes when there's real state or polymorphism.
- Use `@classmethod` for alternate constructors, `@staticmethod` rarely (a module-level function is usually better).
- Use `__init__` to validate state at construction time.

## Don't

- Don't use `print()` for production logging. Use `logging`.
- Don't use mutable default arguments.
- Don't use `global` for mutable state.
- Don't use `eval` / `exec`.
- Don't catch `Exception` and silently `pass`.
- Don't ship `# TODO` / `# FIXME` without a ticket reference.
- Don't compare with `is` for value equality — use `==`. (`is` is for identity / `None`.)
