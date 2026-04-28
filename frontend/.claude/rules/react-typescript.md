# React + TypeScript Rules

## TypeScript

- `strict: true` is required. Don't relax it.
- **No `any`.** Use `unknown` and narrow. ESLint enforces this as an `error`.
- `interface` for component props and public object shapes; `type` for unions, intersections, and aliases.
- Discriminated unions for variant props (`{ status: 'loading' } | { status: 'error'; error: Error } | { status: 'success'; data: T }`).
- Type all parameters and return types on **exported** functions.
- Avoid `as` casts. If you can't avoid one, comment why.
- No non-null assertion (`!`) on values that could legitimately be `null` / `undefined`. Use a guard.
- `// @ts-ignore` is forbidden. `// @ts-expect-error <reason>` only when truly necessary.

## Components

- Function components only. No class components.
- **Named exports only** for components. (Default exports allowed for `React.lazy(() => import(...))` route splits.)
- Component file matches the component name: `UserCard.tsx` exports `UserCard`.
- One component per file (helper sub-components co-located in the same file are fine if internal).
- Props typed via `interface <Component>Props`.
- Children: type as `ReactNode` (not `JSX.Element` — too narrow).

```tsx
interface UserCardProps {
  user: User;
  onSelect?: (id: string) => void;
}

export function UserCard({ user, onSelect }: UserCardProps) { ... }
```

## Hooks

- Follow the **Rules of Hooks**: hooks at the top of a function component, no conditionals, no loops, no early returns above them.
- Custom hooks start with `use`.
- Co-locate hook with component when single-use; promote to `src/hooks/` when shared by ≥2 features.
- Memoize (`useMemo` / `useCallback` / `React.memo`) only when there's a measured perf reason.
- Effect cleanup: return a cleanup function whenever you set up a subscription, timer, or listener.
- `useEffect` that fetches must handle cancellation (`AbortController`) so unmounted components don't update state.

## State

- **Local UI state** — `useState` / `useReducer`.
- **Cross-tree shared state** — context provider in `src/providers/`. Keep providers feature-scoped.
- **Server state** — fetch via an `src/api/` module from inside a hook or event handler. Track `loading` / `error` / `data` explicitly until the team agrees to add a server-state library.
- Never mutate state in place. Spread / replace.

## Imports

- Use the `@/` alias for anything beyond a single `../`. Configured in `vite.config.ts` + `tsconfig.json`.
- Group imports: external packages → `@/...` → `./...` (relative), separated by blank lines.
- No wildcard imports.

## File / folder

- `PascalCase` for component files (`UserCard.tsx`).
- `camelCase` for hooks and utilities (`useDebounce.ts`, `formatCurrency.ts`).
- Test sibling: `UserCard.test.tsx` next to `UserCard.tsx`.

## Don't

- Don't use `any`.
- Don't disable ESLint rules inline without a one-line justification.
- Don't `console.log` in committed code.
- Don't put fetch calls / business logic directly in component bodies — extract to a custom hook or `src/api/` module.
- Don't introduce a new state library (Redux, Zustand, MobX) or a server-state library (TanStack Query, SWR) without team agreement.
