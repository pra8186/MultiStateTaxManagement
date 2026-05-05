import { AxiosError } from 'axios';
import { describe, expect, it } from 'vitest';

import { getApiErrorMessage } from './client';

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
