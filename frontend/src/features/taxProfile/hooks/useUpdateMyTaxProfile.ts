import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import {
  updateMyTaxProfile,
  type CreateTaxProfilePayload,
  type TaxProfileDetails,
} from '@/api/taxProfileApi';
import { getUserFacingApiErrorMessage } from '@/api/client';
import { showErrorToast, showSuccessToast } from '@/lib/appToast';
import { TAX_PROFILE_QUERY_KEY } from './useLatestTaxProfile';
import { useAuth } from '@/providers/AuthContext';

export type UpdateTaxProfileError = {
  status: number;
  message: string;
};

function toUpdateError(err: unknown): UpdateTaxProfileError {
  if (axios.isAxiosError(err) && err.response) {
    const status = err.response.status;
    const data = err.response.data as { message?: string } | undefined;
    return {
      status,
      message: data?.message ?? 'Something went wrong',
    };
  }
  return {
    status: 0,
    message: getUserFacingApiErrorMessage(err),
  };
}

export function useUpdateMyTaxProfile() {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const { refresh } = useAuth();

  return useMutation<TaxProfileDetails, UpdateTaxProfileError, CreateTaxProfilePayload>({
    mutationFn: async (payload) => {
      try {
        return await updateMyTaxProfile(payload);
      } catch (err) {
        throw toUpdateError(err);
      }
    },
    onSuccess: async () => {
      showSuccessToast('Tax profile saved');
      await queryClient.invalidateQueries({ queryKey: TAX_PROFILE_QUERY_KEY });
      await refresh();
      navigate('/tax-profile');
    },
    onError: (err) => {
      if (err.status >= 400 && err.status < 500) {
        showErrorToast(err.message);
      } else {
        showErrorToast(getUserFacingApiErrorMessage(err));
      }
    },
  });
}
