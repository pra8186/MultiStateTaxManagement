import axios from 'axios';

export const BACKEND_SERVER_TIMEOUT_MESSAGE = 'Backend server Connection time out';

export function isHttpStatus(error: unknown, status: number): boolean {
  return axios.isAxiosError(error) && error.response?.status === status;
}

/**
 * True when the request never reached a healthy backend (network down, proxy timeout, etc.).
 */
export function isBackendUnavailableError(error: unknown): boolean {
  if (!axios.isAxiosError(error)) {
    return false;
  }
  if (!error.response) {
    const code = error.code ?? '';
    return (
      code === 'ERR_NETWORK' ||
      code === 'ECONNABORTED' ||
      code === 'ETIMEDOUT' ||
      code === 'ERR_CONNECTION_REFUSED' ||
      code === 'ECONNREFUSED' ||
      error.message === 'Network Error'
    );
  }
  const status = error.response.status;
  if (status === 502 || status === 503 || status === 504) {
    return true;
  }
  // Dev/preview proxy often returns 5xx with a non-API body when the backend is unreachable.
  if (status >= 500 && getApiErrorMessage(error) == null) {
    return true;
  }
  return false;
}

/**
 * User-facing message for any API failure, including backend unavailable.
 */
export function getUserFacingApiErrorMessage(
  error: unknown,
  fallback = 'Something went wrong. Please try again.',
): string {
  if (isBackendUnavailableError(error)) {
    return BACKEND_SERVER_TIMEOUT_MESSAGE;
  }
  const fromApi = getApiErrorMessage(error);
  if (fromApi) {
    return fromApi;
  }
  if (axios.isAxiosError(error) && error.message.trim() !== '') {
    return error.message;
  }
  if (error instanceof Error && error.message.trim() !== '') {
    return error.message;
  }
  return fallback;
}

/**
 * Reads a user-facing message from a Spring error JSON body (ErrorResponse,
 * ApiErrorResponse) when present; otherwise returns undefined so callers can
 * fall back to axios.message.
 */
export function getApiErrorMessage(error: unknown): string | undefined {
  if (!axios.isAxiosError(error) || error.response?.data == null) {
    return undefined;
  }
  const data = error.response.data;
  if (typeof data !== 'object') {
    return undefined;
  }
  const record = data as Record<string, unknown>;

  // ApiErrorResponse: { status, error, message } — prefer `message` for validation-style errors.
  if (typeof record.message === 'string' && record.message.trim() !== '') {
    return record.message.trim();
  }

  const err = typeof record.error === 'string' ? record.error.trim() : '';
  const detail = typeof record.detail === 'string' ? record.detail.trim() : '';

  if (detail) {
    return err ? `${err}: ${detail}` : detail;
  }
  if (err) {
    return err;
  }
  return undefined;
}

/**
 * API base URL for axios. Empty = same-origin `/api/...`, which works with:
 * - Vite dev/preview proxy → localhost:APP_PORT (see vite.config.ts)
 * - nginx `/api` proxy in the frontend container (nginx.conf)
 * - Ingress path `/api` on INGRESS_HOST
 *
 * Set VITE_API_BASE_URL only for a cross-origin API (e.g. http://localhost:8080).
 */
function resolveApiBaseUrl(): string {
  const raw = import.meta.env.VITE_API_BASE_URL;
  if (typeof raw === 'string') {
    const trimmed = raw.trim();
    if (trimmed !== '') {
      return trimmed.replace(/\/$/, '');
    }
  }
  return '';
}

export const apiBaseUrl = resolveApiBaseUrl();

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
  baseURL: apiBaseUrl,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (isBackendUnavailableError(error)) {
      void import('@/lib/appToast').then(({ showBackendTimeoutToast }) => {
        showBackendTimeoutToast();
      });
    }
    if (
      axios.isAxiosError(error) &&
      error.response?.status === 401 &&
      !error.config?.url?.includes('/api/v1/auth/')
    ) {
      window.location.href = '/login';
    }
    return Promise.reject(error);
  },
);
