import { useQuery } from '@tanstack/react-query';
import axios from 'axios';
import { getLatestTaxProfile, type TaxProfileDetails } from '@/api/taxProfileApi';

export const TAX_PROFILE_QUERY_KEY = ['taxProfile', 'me', 'latest'] as const;

export interface UseLatestTaxProfileOptions {
  enabled?: boolean;
}

export function useLatestTaxProfile(options?: UseLatestTaxProfileOptions) {
  return useQuery<TaxProfileDetails | null>({
    queryKey: TAX_PROFILE_QUERY_KEY,
    queryFn: async () => {
      try {
        return await getLatestTaxProfile();
      } catch (err) {
        if (axios.isAxiosError(err) && err.response?.status === 404) {
          return null;
        }
        throw err;
      }
    },
    retry: (failureCount, err) => {
      if (axios.isAxiosError(err) && err.response && err.response.status < 500) {
        return false;
      }
      return failureCount < 1;
    },
    enabled: options?.enabled ?? true,
  });
}