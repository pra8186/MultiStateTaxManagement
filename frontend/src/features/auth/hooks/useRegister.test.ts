import { renderHook, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createElement, type ReactNode } from 'react';
import type { AxiosError } from 'axios';

vi.mock('@/api/authApi', () => ({
  registerUser: vi.fn(),
}));

vi.mock('@/lib/appToast', () => ({
  showSuccessToast: vi.fn(),
  showErrorToast: vi.fn(),
}));

const mockNavigate = vi.fn();
vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual<typeof import('react-router-dom')>('react-router-dom');
  return {
    ...actual,
    useNavigate: () => mockNavigate,
  };
});

import { registerUser } from '@/api/authApi';
import { showErrorToast, showSuccessToast } from '@/lib/appToast';
import { useRegister } from './useRegister';

const mockedRegisterUser = vi.mocked(registerUser);
const mockedToastSuccess = vi.mocked(showSuccessToast);
const mockedToastError = vi.mocked(showErrorToast);

function makeWrapper() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  function Wrapper({ children }: { children: ReactNode }) {
    return createElement(
      QueryClientProvider,
      { client: queryClient },
      createElement(MemoryRouter, null, children),
    );
  }
  return Wrapper;
}

function makeAxiosError(status: number, body: object): AxiosError {
  const err = new Error('axios error') as AxiosError;
  err.isAxiosError = true;
  err.name = 'AxiosError';
  // @ts-expect-error partial AxiosResponse is fine for test
  err.response = { status, data: body };
  return err;
}

beforeEach(() => {
  mockedRegisterUser.mockReset();
  mockNavigate.mockReset();
  mockedToastSuccess.mockReset();
  mockedToastError.mockReset();
});

afterEach(() => {
  vi.restoreAllMocks();
});

const VALID_PAYLOAD = {
  email: 'alice@example.com',
  password: 'password123',
  firstName: 'Alice',
  lastName: 'Smith',
  ssn: '123456789',
};

describe('useRegister', () => {
  it('onSuccess_navigatesToCheckYourEmailWithEmailState', async () => {
    mockedRegisterUser.mockResolvedValue({
      userId: 'u-1',
      email: 'alice@example.com',
      firstName: 'Alice',
      lastName: 'Smith',
      role: 'USER',
      createdAt: '2026-05-04T00:00:00Z',
    });

    const { result } = renderHook(() => useRegister(), { wrapper: makeWrapper() });
    result.current.mutate(VALID_PAYLOAD);

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(mockNavigate).toHaveBeenCalledWith('/check-your-email', {
      state: { email: 'alice@example.com' },
    });
    expect(mockedToastSuccess).toHaveBeenCalled();
  });

  it('onError_with409_setsIsDuplicateEmailFlag', async () => {
    mockedRegisterUser.mockRejectedValue(
      makeAxiosError(409, {
        status: 409,
        error: 'Duplicate Email',
        message: 'Email already exists: alice@example.com',
        timestamp: '2026-05-04T00:00:00Z',
      }),
    );

    const { result } = renderHook(() => useRegister(), { wrapper: makeWrapper() });
    result.current.mutate(VALID_PAYLOAD);

    await waitFor(() => expect(result.current.isError).toBe(true));
    expect(result.current.error?.isDuplicateEmail).toBe(true);
    expect(result.current.error?.status).toBe(409);
    // Duplicate email is field-specific — should NOT toast.
    expect(mockedToastError).not.toHaveBeenCalled();
  });

  it('onError_withNetworkError_showsToast', async () => {
    mockedRegisterUser.mockRejectedValue(new Error('network down'));

    const { result } = renderHook(() => useRegister(), { wrapper: makeWrapper() });
    result.current.mutate(VALID_PAYLOAD);

    await waitFor(() => expect(result.current.isError).toBe(true));
    expect(result.current.error?.isDuplicateEmail).toBe(false);
    expect(result.current.error?.status).toBe(0);
    expect(mockedToastError).toHaveBeenCalled();
  });
});