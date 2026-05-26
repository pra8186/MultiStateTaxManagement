import { useQuery, type UseQueryResult } from '@tanstack/react-query';

import { getTaxOverview, type TaxOverviewResult } from '@/api/taxOverviewApi';

export function useTaxOverviewData(
  userId: string | undefined,
  year: number,
): UseQueryResult<TaxOverviewResult, Error> {
  return useQuery<TaxOverviewResult, Error>({
    queryKey: ['taxOverview', userId, year],
    queryFn: () => {
      if (!userId) throw new Error('userId is required');
      return getTaxOverview(userId, year);
    },
    enabled: !!userId,
  });
}
