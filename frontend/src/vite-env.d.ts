/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Backend origin (e.g. http://localhost:7070). Optional — client falls back to 7070. */
  readonly VITE_API_BASE_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}