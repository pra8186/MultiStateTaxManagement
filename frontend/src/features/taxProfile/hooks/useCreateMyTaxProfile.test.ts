import { renderHook, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createElement, type ReactNode } from 'react';
import type { AxiosError } from 'axios';

vi.mock('@/api/taxProfileApi', () => ({
  createMyTaxProfile: vi.fn(),
}));

vi.mock('@/lib/appToast', () => ({
  showSuccessToast: vi.fn(),
  showErrorToast: vi.fn(),
  showInfoToast: vi.fn(),
}));

const refreshMock = vi.fn().mockResolvedValue(undefined);
vi.mock('@/providers/AuthContext', () => ({
  useAuth: () => ({
    user: null,
    isAuthenticated: false,
    isLoading: false,
    login: vi.fn(),
    googleLogin: vi.fn(),
    logout: vi.fn(),
    refresh: refreshMock,
  }),
}));

import { createMyTaxProfile } from '@/api/taxProfileApi';
import { showErrorToast, showSuccessToast } from '@/lib/appToast';
import { useCreateMyTaxProfile } from './useCreateMyTaxProfile';
import { TAX_PROFILE_QUERY_KEY } from './useLatestTaxProfile';

const mockedCreate = vi.mocked(createMyTaxProfile);
const mockedToastSuccess = vi.mocked(showSuccessToast);
const mockedToastError = vi.mocked(showErrorToast);

interface WrapperResult {
  Wrapper: ({ children }: { children: ReactNode }) => ReturnType<typeof createElement>;
  queryClient: QueryClient;
}

function makeWrapper(): WrapperResult {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  function Wrapper({ children }: { children: ReactNode }) {
    return createElement(QueryClientProvider, { client: queryClient }, children);
  }
  return { Wrapper, queryClient };
}

function makeAxiosError(status: number, body: object): AxiosError {
  const err = new Error('axios error') as AxiosError;
  err.isAxiosError = true;
  err.name = 'AxiosError';
  // @ts-expect-error partial AxiosResponse is fine for test
  err.response = { status, data: body };
  return err;
}

const VALID_PAYLOAD = {
  homeStateCode: 'CA',
  filingStatus: 'SINGLE' as const,
  dependentCount: 0,
};

beforeEach(() => {
  mockedCreate.mockReset();
  refreshMock.mockClear();
  mockedToastSuccess.mockReset();
  mockedToastError.mockReset();
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('useCreateMyTaxProfile', () => {
  it('onSuccess_invalidatesProfileQueryAndCallsAuthRefresh', async () => {
    mockedCreate.mockResolvedValue({
      message: '',
      userId: 'u-1',
      firstName: 'A',
      lastName: 'B',
      email: 'a@b.com',
      profileId: 'p-1',
      homeStateCode: 'CA',
      homeStateName: 'California',
      taxYear: 2026,
      filingStatus: 'SINGLE',
      dependentCount: 0,
    });

    const { Wrapper, queryClient } = makeWrapper();
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');

    const { result } = renderHook(() => useCreateMyTaxProfile(), { wrapper: Wrapper });
    result.current.mutate(VALID_PAYLOAD);

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(mockedToastSuccess).toHaveBeenCalled();
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: TAX_PROFILE_QUERY_KEY });
    expect(refreshMock).toHaveBeenCalled();
  });

  it('onError_with409_invalidatesProfileQuery', async () => {
    mockedCreate.mockRejectedValue(
      makeAxiosError(409, { message: 'already exists' }),
    );

    const { Wrapper, queryClient } = makeWrapper();
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries');

    const { result } = renderHook(() => useCreateMyTaxProfile(), { wrapper: Wrapper });
    result.current.mutate(VALID_PAYLOAD);

    await waitFor(() => expect(result.current.isError).toBe(true));
    expect(result.current.error?.isDuplicateProfile).toBe(true);
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: TAX_PROFILE_QUERY_KEY });
    expect(refreshMock).toHaveBeenCalled();
    // Duplicate is informational, not an error toast.
    expect(mockedToastError).not.toHaveBeenCalled();
  });

  it('onError_withNetworkError_showsToast', async () => {
    mockedCreate.mockRejectedValue(new Error('network down'));

    const { Wrapper } = makeWrapper();
    const { result } = renderHook(() => useCreateMyTaxProfile(), { wrapper: Wrapper });
    result.current.mutate(VALID_PAYLOAD);

    await waitFor(() => expect(result.current.isError).toBe(true));
    expect(result.current.error?.status).toBe(0);
    expect(mockedToastError).toHaveBeenCalled();
  });
});