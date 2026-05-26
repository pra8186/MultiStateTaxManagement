import { apiClient } from '@/api/client';

export interface TaxProfileDetails {
  message: string;
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
  profileId: string;
  homeStateCode: string;
  homeStateName: string;
  taxYear: number;
  filingStatus: 'SINGLE' | 'MFJ' | 'MFS' | 'HOH';
  dependentCount: number;
}

export interface CreateTaxProfilePayload {
  homeStateCode: string;
  filingStatus: 'SINGLE' | 'MFJ' | 'MFS' | 'HOH';
  dependentCount: number;
}

export interface StateOption {
  stateCode: string;
  stateName: string;
}

export async function getLatestTaxProfile(): Promise<TaxProfileDetails> {
  const { data } = await apiClient.get<TaxProfileDetails>('/api/v1/profiles/me/latest');
  return data;
}

export async function createMyTaxProfile(
  payload: CreateTaxProfilePayload,
): Promise<TaxProfileDetails> {
  const { data } = await apiClient.post<TaxProfileDetails>('/api/v1/profiles/me', payload);
  return data;
}

export async function getStates(): Promise<StateOption[]> {
  const { data } = await apiClient.get<StateOption[]>('/api/v1/profiles/states');
  return data;
}

export async function checkEditProfileAllowed(userId: string): Promise<void> {
  await apiClient.get('/api/v1/profiles/edit_profile', {
    params: { userId },
  });
}

export async function updateMyTaxProfile(
  payload: CreateTaxProfilePayload,
): Promise<TaxProfileDetails> {
  const { data } = await apiClient.put<TaxProfileDetails>(
    '/api/v1/profiles/update_profile',
    payload,
  );
  return data;
}