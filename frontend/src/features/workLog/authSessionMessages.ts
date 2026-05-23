import { getApiErrorMessage, getUserFacingApiErrorMessage, isHttpStatus } from '@/api/client';

/** User-facing message for failed session / JWT validation via /api/v1/auth/me. */
export function sessionValidationMessage(error: unknown): string {
  const fromApi = getApiErrorMessage(error);
  if (fromApi && fromApi.length > 0) {
    return fromApi;
  }
  if (isHttpStatus(error, 401)) {
    return 'Your session has expired or you are not signed in. Please sign in again.';
  }
  if (isHttpStatus(error, 403)) {
    return 'You are not authorized to access this page. Please sign in again.';
  }
  return getUserFacingApiErrorMessage(
    error,
    'Unable to verify your session. Please try again or sign in.',
  );
}
