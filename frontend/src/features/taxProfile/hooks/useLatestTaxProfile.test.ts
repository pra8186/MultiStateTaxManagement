import { renderHook, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createElement, type ReactNode } from 'react';
import type { AxiosError } from 'axios';

vi.mock('@/api/taxProfileApi', () => ({
  getLatestTaxProfile: vi.fn(),
}));

import { getLatestTaxProfile } from '@/api/taxProfileApi';
import { useLatestTaxProfile } from './useLatestTaxProfile';

const mockedGetLatest = vi.mocked(getLatestTaxProfile);

function makeWrapper() {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: { retry: false, retryDelay: 0 },
      mutations: { retry: false },
    },
  });
  function Wrapper({ children }: { children: ReactNode }) {
    return createElement(QueryClientProvider, { client: queryClient }, children);
  }
  return Wrapper;
}

function makeAxiosError(status: number): AxiosError {
  const err = new Error('axios error') as AxiosError;
  err.isAxiosError = true;
  err.name = 'AxiosError';
  // @ts-expect-error partial AxiosResponse is fine for test
  err.response = { status, data: {} };
  return err;
}

beforeEach(() => {
  mockedGetLatest.mockReset();
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('useLatestTaxProfile', () => {
  it('returnsNull_on404', async () => {
    mockedGetLatest.mockRejectedValue(makeAxiosError(404));

    const { result } = renderHook(() => useLatestTaxProfile(), { wrapper: makeWrapper() });

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(result.current.data).toBeNull();
  });

  it('propagatesError_onNon404', async () => {
    mockedGetLatest.mockRejectedValue(makeAxiosError(500));

    const { result } = renderHook(() => useLatestTaxProfile(), { wrapper: makeWrapper() });

    await waitFor(() => expect(result.current.isError).toBe(true));
  });
});