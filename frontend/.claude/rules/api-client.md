# API Client Rules

## One client, one place

- A single configured axios instance lives in `src/api/client.ts`:
  ```ts
  import axios from 'axios';

  export const apiClient = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL,
    withCredentials: true,
    headers: { 'Content-Type': 'application/json' },
  });
  ```
- All HTTP goes through `apiClient`. Components must not import `axios` directly.
- `fetch()` is not used.
- Add a `timeout` field on `apiClient` once a real timeout policy is decided (default axios is no timeout — set one before shipping production traffic).

## One module per backend resource

- `src/api/users.ts`, `src/api/orders.ts`, `src/api/<resource>.ts` — one file per backend resource.
- Each function is fully typed (input + output):
  ```ts
  export async function getUser(id: string): Promise<User> {
    const { data } = await apiClient.get<User>(`/users/${id}`);
    return data;
  }
  ```
- Types live in the same file or a sibling `<resource>.types.ts`.

## How components consume the API

- Components never call `apiClient` directly. They go through:
  1. An `src/api/<resource>.ts` function (the typed wrapper), and
  2. A custom hook or event handler that calls it.
- Track `loading` / `error` / `data` explicitly until the team agrees to add a server-state library (TanStack Query, SWR). Keep the loading/error shape consistent across hooks.

```ts
export function useUser(id: string | undefined) {
  const [data, setData] = useState<User | null>(null);
  const [error, setError] = useState<AppError | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!id) return;
    const controller = new AbortController();
    setLoading(true);
    getUser(id, { signal: controller.signal })
      .then(setData)
      .catch((e) => { if (!controller.signal.aborted) setError(e); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [id]);

  return { data, error, loading };
}
```

## Auth

- Auth uses **httpOnly cookies**. The axios client sets `withCredentials: true`.
- **Never** put tokens in `localStorage` or `sessionStorage`.
- Never read or set the auth cookie from JS. The browser handles it.
- A 401 response from the server should trigger redirect to login. Wire this up in a response interceptor in `client.ts` (the scaffold currently has none — add it once auth lands; do not duplicate the redirect at every call site).

## Errors

- When error normalization is needed, add a response interceptor that maps to a single `AppError` (with `code`, `message`, `status`):
  ```ts
  apiClient.interceptors.response.use(
    (r) => r,
    (error: AxiosError<ApiErrorBody>) => Promise.reject(toAppError(error)),
  );
  ```
- Components and hooks consume `AppError`, not raw axios errors.
- Surface user-visible errors via `react-hot-toast` (already wired in `App.tsx`) or a shared `<ErrorMessage>`.

## Environment

- Base URL: `import.meta.env.VITE_API_BASE_URL`. Set in repo-root `.env`. Vite reads it via `envDir: '..'` in `vite.config.ts`.
- Any new env var must be `VITE_`-prefixed to reach the client. Add it to the consolidated `.env.example`.

## Don't

- Don't `import axios from 'axios'` outside `src/api/client.ts`.
- Don't store auth tokens in `localStorage` / `sessionStorage`.
- Don't hardcode the API URL.
- Don't catch errors in API modules and return `{}` / `null` — let them throw and let the caller handle them.
- Don't leak internal axios error shapes into components.
- Don't put a request inside a component body — call from a hook / event handler.
