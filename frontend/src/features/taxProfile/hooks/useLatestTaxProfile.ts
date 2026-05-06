import { useQuery } from '@tanstack/react-query';
import axios from 'axios';
import { getLatestTaxProfile, type TaxProfileDetails } from '@/api/taxProfileApi';

export const TAX_PROFILE_QUERY_KEY = ['taxProfile', 'me', 'latest'] as const;

export function useLatestTaxProfile() {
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
  });
}