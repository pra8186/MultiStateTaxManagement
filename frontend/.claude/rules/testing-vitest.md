# Frontend Testing Rules (Vitest + RTL)

## Stack

- **Vitest** for the test runner.
- **@testing-library/react** for rendering.
- **@testing-library/user-event** for interactions (`userEvent.setup()` per test).
- **@testing-library/jest-dom** matchers — registered in `vitest.setup.ts`.
- Network mocking: stub the typed `src/api/<resource>.ts` function (with `vi.mock('@/api/<resource>')` or a hand-rolled fake). Don't `vi.mock('axios')` — mock the module, not the transport.

Setup file: `frontend/vitest.setup.ts`. Add new global setup there.

## What to test

- Every component with logic (props branching, conditional render, event handler) gets a test.
- Every custom hook gets a test (use `renderHook` from RTL).
- Every function in `src/api/` and `src/lib/` gets a test.
- Coverage gate: **≥80%**.

## File layout

- Sibling test file: `UserCard.test.tsx` next to `UserCard.tsx`.
- Or a `__tests__/` folder for grouping when there are many helper tests for one module.

## Naming

- Group with `describe('<ComponentName>', () => { ... })`.
- Test name reads as a sentence: `it('shows the user email when user is provided', ...)`.
- Use `it` (not `test`) for prose readability.

## Patterns

- Test **behavior through the user interface**:
  - `screen.getByRole('button', { name: /save/i })` over `getByTestId('save-btn')`.
  - `userEvent.click(button)` over `fireEvent.click(button)`.
- For async: prefer `await screen.findBy...` over `waitFor` when you need an element to appear.
- Reset module mocks between tests (`vi.resetAllMocks()` or `vi.restoreAllMocks()` in `afterEach`).

## Anti-patterns

- `vi.mock('axios')` — mock the typed API module instead.
- Asserting on rendered class names (`expect(el).toHaveClass('bg-red-500')`) — assert on user-visible behavior.
- Tests using arbitrary `setTimeout` / `await new Promise(r => setTimeout(r, 100))`.
- Tests with no `expect` calls.
- Tests that depend on `Date.now()` without faking time (`vi.useFakeTimers()`).
- Snapshot tests for anything beyond static UI (snapshots rot fast on dynamic UIs).
- Shallow rendering / Enzyme-style `.instance()`.

## Hook tests

```ts
import { renderHook, act } from '@testing-library/react';
import { useCounter } from './useCounter';

describe('useCounter', () => {
  it('increments by one', () => {
    const { result } = renderHook(() => useCounter());
    act(() => result.current.increment());
    expect(result.current.count).toBe(1);
  });
});
```

If a hook depends on a context provider (e.g., something from `src/providers/`), wrap it in a `wrapper` factory.

## Mocking the API layer

```ts
import { vi } from 'vitest';
import * as usersApi from '@/api/users';

vi.spyOn(usersApi, 'getUser').mockResolvedValue({ id: '1', email: 'a@b.c' });
```

Or `vi.mock('@/api/users', () => ({ getUser: vi.fn() }))` at the top of the file. Reset between tests.

## Mock data

- Co-locate factory functions in `__tests__/factories/` or alongside the test.
- Keep factories minimal — set only fields the test cares about; default the rest.

## Don't

- Don't ship `it.only` / `describe.only` / `it.skip` in committed code.
- Don't write a test that always passes.
- Don't catch errors in tests to make them green — let assertions fail loudly.
- Don't share mutable module state across tests without resetting in `afterEach`.
