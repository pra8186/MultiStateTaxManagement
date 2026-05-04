import axios from 'axios';

// Components and hooks should not import axios directly (per repo rules) — use
// this helper to inspect HTTP status. Centralizing here keeps the axios surface
// confined to src/api/.
export function isHttpStatus(error: unknown, status: number): boolean {
  return axios.isAxiosError(error) && error.response?.status === status;
}

/**
 * Shared axios instance for all backend API calls.
 *
 * Usage: import { apiClient } from '@/api/client';
 *
 * NOTE: Request/response interceptors (e.g. 401 redirect to /login) will be
 * added by the story-2 owner when the auth context exists. Do not add
 * interceptors that depend on auth state before then.
 */
export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});
