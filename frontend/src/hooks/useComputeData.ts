import { useQuery, type UseQueryResult } from '@tanstack/react-query';
import { getCompute, type ComputeResult } from '@/api/computeApi';

const REFETCH_INTERVAL_MS = 30_000;

export function useComputeData(
  profileId: string | undefined,
  year: number,
): UseQueryResult<ComputeResult, Error> {
  return useQuery<ComputeResult, Error>({
    queryKey: ['compute', profileId, year],
    queryFn: () => {
      if (!profileId) {
        throw new Error('profileId is required');
      }
      return getCompute(profileId, year);
    },
    enabled: Boolean(profileId),
    refetchInterval: REFETCH_INTERVAL_MS,
    refetchOnWindowFocus: true,
  });
}
