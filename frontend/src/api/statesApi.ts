import { apiClient } from '@/api/client';

export interface StateOptionDto {
  stateCode: string;
  stateName: string;
}

export async function fetchStates(): Promise<StateOptionDto[]> {
  const { data } = await apiClient.get<StateOptionDto[]>('/api/v1/states');
  return data;
}
