import { useQuery } from '@tanstack/react-query';
import { getStates, type StateOption } from '@/api/taxProfileApi';

export const STATES_QUERY_KEY = ['states'] as const;

export function useStates() {
  return useQuery<StateOption[]>({
    queryKey: STATES_QUERY_KEY,
    queryFn: getStates,
    staleTime: 60 * 60 * 1000,
  });
}