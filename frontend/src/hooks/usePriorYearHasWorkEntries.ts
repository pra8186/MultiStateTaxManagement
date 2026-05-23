import { useQuery } from '@tanstack/react-query';

import { isHttpStatus } from '@/api/client';
import { getCompute } from '@/api/computeApi';
import { getCalendarYearAnchor } from '@/lib/dashboardYears';

/**
 * Probes whether the user has work day entries for the calendar year before the current year.
 * Uses the existing compute endpoint (404 or empty states ⇒ no entries).
 */
export function usePriorYearHasWorkEntries(userId: string | undefined) {
  const priorYear = getCalendarYearAnchor() - 1;

  return useQuery({
    queryKey: ['compute', 'yearProbe', userId, priorYear],
    queryFn: async (): Promise<boolean> => {
      if (!userId) return false;
      try {
        const result = await getCompute(userId, priorYear);
        return result.states.length > 0;
      } catch (error: unknown) {
        if (isHttpStatus(error, 404)) return false;
        throw error;
      }
    },
    enabled: !!userId,
    staleTime: 5 * 60_000,
    retry: false,
  });
}
