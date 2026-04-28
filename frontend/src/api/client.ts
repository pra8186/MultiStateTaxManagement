import axios from 'axios';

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
