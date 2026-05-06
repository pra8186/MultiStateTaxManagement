import { useMutation, useQueryClient } from '@tanstack/react-query';
import axios from 'axios';
import toast from 'react-hot-toast';
import {
  createMyTaxProfile,
  type CreateTaxProfilePayload,
  type TaxProfileDetails,
} from '@/api/taxProfileApi';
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
    message: 'Network error. Please check your connection and try again.',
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
      toast.success('Tax profile created');
      await queryClient.invalidateQueries({ queryKey: TAX_PROFILE_QUERY_KEY });
      await refresh();
    },
    onError: async (err) => {
      if (err.isDuplicateProfile) {
        toast('Profile already exists — refreshing.', { icon: 'ℹ️' });
        await queryClient.invalidateQueries({ queryKey: TAX_PROFILE_QUERY_KEY });
        await refresh();
      } else if (err.status >= 400 && err.status < 500) {
        toast.error(err.message);
      } else {
        toast.error('Something went wrong. Please try again.');
      }
    },
  });
}