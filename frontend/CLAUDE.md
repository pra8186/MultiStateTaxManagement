# Frontend — Coding Standards (React / TypeScript)

This file governs the **frontend** module only. Backend and analytics have their own `CLAUDE.md`. The detailed rules in `.claude/rules/` extend these standards.

Stack: **Vite, React 18, TypeScript (strict), Tailwind CSS, axios, React Router, react-hook-form + yup, react-hot-toast, Vitest + React Testing Library, ESLint, Prettier**.

---

## Folder layout

```
src/
├── api/         # axios client + per-resource modules (one file per backend resource)
├── components/  # reusable presentational components
├── features/    # feature-scoped UI + hooks + state (vertical slices)
├── hooks/       # cross-cutting custom hooks
├── layouts/     # page layout shells
├── lib/         # framework-agnostic utilities
├── providers/   # React context providers
├── routes.tsx   # route definitions
└── main.tsx     # entry
```

- A new backend resource → one file in `src/api/<resource>.ts` exporting typed functions.
- Feature-scoped state, components, and hooks belong in `src/features/<feature>/`. Promote to `components/` or `hooks/` only when reused by ≥2 features.
- No business logic in components — extract to a hook or service module.

## TypeScript rules

- `strict: true` is enforced — keep it that way.
- **No `any`.** Use `unknown` + narrowing if a type is truly unknown. ESLint enforces `@typescript-eslint/no-explicit-any: error`.
- Prefer `interface` for public component props, `type` for unions and aliases.
- Discriminated unions for variant props (e.g. `loading | error | success` states) — never optional fields that should be mutually exclusive.
- **Named exports only** for components (no `export default`). Default exports are fine for route lazy-loading.
- Type all function parameters and return types on exported functions.
- No `// @ts-ignore`. Use `// @ts-expect-error` with a one-line reason if absolutely necessary.

## React rules

- Function components only. No class components.
- Follow the **Rules of Hooks** — `eslint-plugin-react-hooks` is enforced.
- Co-locate hook with the component when single-use; promote to `hooks/` when shared.
- Memoize (`useMemo`, `useCallback`, `React.memo`) only when there is a measured perf reason. Premature memoization is noise.
- Use `useState`/`useReducer` for local UI state. Use a context provider in `src/providers/` for cross-tree shared state.
- Always provide a stable `key` for list items — never the index unless the list is static.
- Accessibility: every interactive element has a label, form inputs have associated `<label>`, modals trap focus, semantic HTML over `<div>`.

## Tailwind / styling

- Utility classes only — no ad-hoc CSS modules or styled-components without team agreement.
- Design tokens (colors, spacing, radii) live in `tailwind.config.ts`. Don't hardcode hex values in JSX — use semantic tokens (e.g., `bg-bg-body`, `text-accent-light`).
- For conditional classes, use template-literal joins or a small inline helper. If conditional class logic spans more than two flags, extract a helper or pull `clsx` in (and document the choice).
- Co-locate component styles with the component. No global CSS beyond `index.css` resets.

## API / data fetching

- All HTTP goes through the axios instance in `src/api/client.ts`. It is configured with `baseURL: import.meta.env.VITE_API_BASE_URL` and `withCredentials: true`.
- One module per backend resource: `src/api/users.ts`, `src/api/orders.ts`, etc. Each function has typed input + output.
- Components must not call `axios` directly — go through an `src/api/` module, called from a hook or event handler.
- Keep API modules thin: parse the response, throw on failure, let the caller handle the error state.
- Never put auth tokens in `localStorage` / `sessionStorage`. Auth uses httpOnly cookies (`withCredentials: true`).
- When error normalization is needed, add an axios response interceptor in `src/api/client.ts` that maps to a single `AppError` shape — components and hooks consume `AppError`, not raw axios errors.

## Error handling

- Wrap async operations in try-catch in the calling hook / event handler.
- Show user-friendly errors via `react-hot-toast` (already wired in `App.tsx`) — never raw error objects.
- For form validation use **react-hook-form + yup** (already in `package.json`) — `yupResolver` from `@hookform/resolvers/yup`.
- Add a top-level `<ErrorBoundary>` (write a small one in `src/components/` or `src/providers/` when a feature needs it) to catch render errors and show a fallback. The scaffold currently does not include one — add it the first time async render-time errors are possible.

## Testing

- Framework: **Vitest + React Testing Library + user-event**. Setup: `vitest.setup.ts` (registers `@testing-library/jest-dom` matchers).
- Every component with logic (props branching, conditional render, event handling) has a test.
- Test **behavior** through the user interface, not implementation details. No `.instance()`, no shallow rendering.
- Use `screen.getByRole(...)` over test-ids when possible.
- Mock the network at the boundary: stub the relevant `src/api/<resource>.ts` function with `vi.mock('@/api/<resource>')` (or hand-rolled fakes). Avoid `vi.mock('axios')` directly — mock the typed module, not the transport.
- Coverage gate: **≥80%**.

## Configuration & secrets

- The repo-root `.env` (one level up) is the single source of truth. `vite.config.ts` sets `envDir: '..'`.
- Only `VITE_`-prefixed variables reach the client bundle. Never put server secrets in a `VITE_` var.
- Read env via `import.meta.env.VITE_*`. Never hardcode the API URL.

## Don't

- Don't import from `../../../` chains — use the `@/` alias configured in `vite.config.ts` + `tsconfig.json`.
- Don't disable ESLint rules inline without a one-line justification.
- Don't use `any` (ESLint will error).
- Don't store auth tokens in `localStorage` / `sessionStorage`.
- Don't leak environment variables without the `VITE_` prefix.
- Don't commit generated files (`dist/`, `.vite/`, coverage reports).
- Don't introduce a UI framework (MUI, Chakra) without team approval — Tailwind is the system.
- Don't add a new state library (Redux, Zustand, MobX) or a server-state library (TanStack Query, SWR) without team agreement — they pull weight you'll have to maintain.
