import { AxiosError } from 'axios';
import { describe, expect, it } from 'vitest';

import {
  BACKEND_SERVER_TIMEOUT_MESSAGE,
  getApiErrorMessage,
  getUserFacingApiErrorMessage,
  isBackendUnavailableError,
} from './client';

function axiosError(status: number, data: unknown): AxiosError {
  return new AxiosError('Request failed', 'ERR_BAD_RESPONSE', undefined, undefined, {
    status,
    statusText: status === 404 ? 'Not Found' : 'Error',
    data,
    headers: {},
    config: {} as never,
  });
}

describe('getApiErrorMessage', () => {
  it('returns Spring ErrorResponse single-field message', () => {
    const err = axiosError(404, { error: 'No tax rule found for state: FL, year: 2026', detail: null });
    expect(getApiErrorMessage(err)).toBe('No tax rule found for state: FL, year: 2026');
  });

  it('returns error and detail for two-field ErrorResponse', () => {
    const err = axiosError(500, {
      error: 'Tax computation failed',
      detail: 'No work day entries found for profile: x',
    });
    expect(getApiErrorMessage(err)).toBe('Tax computation failed: No work day entries found for profile: x');
  });

  it('prefers ApiErrorResponse message', () => {
    const err = axiosError(400, {
      status: 400,
      error: 'Validation Error',
      message: 'End date must be on or after start date.',
    });
    expect(getApiErrorMessage(err)).toBe('End date must be on or after start date.');
  });

  it('returns undefined for non-axios errors', () => {
    expect(getApiErrorMessage(new Error('plain'))).toBeUndefined();
  });
});

function networkAxiosError(code: string): AxiosError {
  const err = new AxiosError('Network Error', code);
  err.isAxiosError = true;
  return err;
}

describe('isBackendUnavailableError', () => {
  it('returns true for network errors without a response', () => {
    expect(isBackendUnavailableError(networkAxiosError('ERR_NETWORK'))).toBe(true);
  });

  it('returns true for gateway timeout responses', () => {
    const err = new AxiosError('Gateway Timeout', 'ERR_BAD_RESPONSE', undefined, undefined, {
      status: 504,
      statusText: 'Gateway Timeout',
      data: {},
      headers: {},
      config: {} as never,
    });
    expect(isBackendUnavailableError(err)).toBe(true);
  });

  it('returns true for proxy 500 responses without an API error body', () => {
    const err = new AxiosError('Internal Server Error', 'ERR_BAD_RESPONSE', undefined, undefined, {
      status: 500,
      statusText: 'Internal Server Error',
      data: '<html>proxy error</html>',
      headers: {},
      config: {} as never,
    });
    expect(isBackendUnavailableError(err)).toBe(true);
  });

  it('returns false for application 500 responses with an API error body', () => {
    const err = axiosError(500, {
      error: 'Tax computation failed',
      detail: 'Unexpected failure',
    });
    expect(isBackendUnavailableError(err)).toBe(false);
  });

  it('returns false for normal API validation errors', () => {
    expect(isBackendUnavailableError(axiosError(400, { message: 'bad input' }))).toBe(false);
  });
});

describe('getUserFacingApiErrorMessage', () => {
  it('returns backend timeout message when server is unavailable', () => {
    expect(getUserFacingApiErrorMessage(networkAxiosError('ERR_NETWORK'))).toBe(
      BACKEND_SERVER_TIMEOUT_MESSAGE,
    );
  });
});
