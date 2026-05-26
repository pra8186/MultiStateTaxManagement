import { useMutation, useQueryClient } from '@tanstack/react-query';
import axios from 'axios';
import {
  createMyTaxProfile,
  type CreateTaxProfilePayload,
  type TaxProfileDetails,
} from '@/api/taxProfileApi';
import { getUserFacingApiErrorMessage } from '@/api/client';
import { showErrorToast, showInfoToast, showSuccessToast } from '@/lib/appToast';
import { TAX_PROFILE_QUERY_KEY } from './useLatestTaxProfile';
import { useAuth } from '@/providers/AuthContext';

export type CreateTaxProfileError = {
  status: number;
  message: string;
  isDuplicateProfile: boolean;
};

function toCreateError(err: unknown): CreateTaxProfileError {
  if (axios.isAxiosError(err) && err.response) {
    const status = err.response.status;
    const data = err.response.data as { message?: string } | undefined;
    return {
      status,
      message: data?.message ?? 'Something went wrong',
      isDuplicateProfile: status === 409,
    };
  }
  return {
    status: 0,
    message: getUserFacingApiErrorMessage(err),
    isDuplicateProfile: false,
  };
}

export function useCreateMyTaxProfile() {
  const queryClient = useQueryClient();
  const { refresh } = useAuth();

  return useMutation<TaxProfileDetails, CreateTaxProfileError, CreateTaxProfilePayload>({
    mutationFn: async (payload) => {
      try {
        return await createMyTaxProfile(payload);
      } catch (err) {
        throw toCreateError(err);
      }
    },
    onSuccess: async () => {
      showSuccessToast('Tax profile created');
      await queryClient.invalidateQueries({ queryKey: TAX_PROFILE_QUERY_KEY });
      await refresh();
    },
    onError: async (err) => {
      if (err.isDuplicateProfile) {
        showInfoToast('Profile already exists — refreshing.');
        await queryClient.invalidateQueries({ queryKey: TAX_PROFILE_QUERY_KEY });
        await refresh();
      } else if (err.status >= 400 && err.status < 500) {
        showErrorToast(err.message);
      } else {
        showErrorToast(getUserFacingApiErrorMessage(err));
      }
    },
  });
}
