# StateTrack Frontend

React + TypeScript + Vite client for StateTrack, a multi-state tax compliance web app.

## Prerequisites

- Node.js 20 LTS (see `engines` in `package.json`)
- npm (bundled with Node)
- The StateTrack backend must be cloned and running locally at `http://localhost:8080`. The backend lives as a sibling folder at `../backend` in this repository.

## Setup

Env config lives in the **repo-root** `.env` (one level up). Copy `../.env.example` to `../.env` once for the whole monorepo. Vite reads it via `envDir: '..'` in `vite.config.ts`. Only variables prefixed `VITE_` reach the client bundle.

```
npm install
npm run dev
```

The dev server runs on Vite's default port. `VITE_API_BASE_URL` in the repo-root `.env` should point to the backend (defaults to `http://localhost:8080`). Auth uses httpOnly cookies, so the axios client is configured with `withCredentials: true`.

## Available scripts

- `npm run dev` — start the Vite dev server with HMR.
- `npm run build` — type-check with `tsc -b` and produce a production bundle in `dist/`.
- `npm run preview` — serve the production build locally.
- `npm run lint` — run ESLint across the project; fails on any warning.
- `npm run format` — run Prettier over `src/`.
- `npm run test` — run the Vitest suite once.
- `npm run test:watch` — run Vitest in watch mode.
- `npm run test:ui` — open the Vitest UI.

## Folder structure

```
src/
├── api/           shared axios client
├── components/    cross-feature reusable components
├── features/      one subfolder per story/feature
├── hooks/         cross-feature reusable hooks
├── layouts/       page layout components (sidebars, shells)
├── lib/           low-level utilities (pure functions, constants)
├── providers/     context providers mounted near the root
├── App.tsx        app root; mounts router and Toaster
├── routes.tsx     central route definitions
├── main.tsx       Vite entry
└── index.css      Tailwind entry + base styles
```

### Adding a new feature

Create `src/features/<feature>/` with the subfolders you need:

```
src/features/<feature>/
├── components/    feature-local components
├── hooks/         feature-local hooks
├── pages/         route-level page components
└── schemas/       Yup validation schemas (optional)
```

Feature-local code stays inside the feature folder. Only promote to `src/components/`, `src/hooks/`, etc. when the code is genuinely shared across features.

## Tech stack

Vite, TypeScript (strict), Tailwind CSS, React Router v6, React Hook Form + Yup, Axios, react-hot-toast, Vitest + React Testing Library, ESLint + Prettier.

## Tailwind theme

Color, radius, and font tokens live in `tailwind.config.ts`. Names mirror the CSS variables used in the design mock (`bg-body`, `bg-card`, `text-primary`, `accent`, etc.), so translating a mocked screen into code is a direct name-to-name mapping. The app uses a single theme — no light/dark toggle.