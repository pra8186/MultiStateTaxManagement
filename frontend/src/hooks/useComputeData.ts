import { useQuery, type UseQueryResult } from '@tanstack/react-query';
import { getCompute, type ComputeResult } from '@/api/computeApi';

const REFETCH_INTERVAL_MS = 30_000;

export function useComputeData(
  userId: string | undefined,
  year: number,
): UseQueryResult<ComputeResult, Error> {
  return useQuery<ComputeResult, Error>({
    queryKey: ['compute', userId, year],
    queryFn: () => {
      if (!userId) {
        throw new Error('userId is required');
      }
      return getCompute(userId, year);
    },
    enabled: Boolean(userId),
    refetchInterval: REFETCH_INTERVAL_MS,
    refetchOnWindowFocus: true,
  });
}
