import { useMutation } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import { checkEditProfileAllowed } from '@/api/taxProfileApi';
import { getUserFacingApiErrorMessage } from '@/api/client';
import { showErrorToast } from '@/lib/appToast';
import { useAuth } from '@/providers/AuthContext';

export type EditTaxProfileGateError = {
  status: number;
  message: string;
};

function toEditGateError(err: unknown): EditTaxProfileGateError {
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

export function useRequestEditTaxProfile() {
  const navigate = useNavigate();
  const { user } = useAuth();

  return useMutation<void, EditTaxProfileGateError, void>({
    mutationFn: async () => {
      if (!user?.userId) {
        throw { status: 401, message: 'Not authenticated' };
      }
      try {
        await checkEditProfileAllowed(user.userId);
      } catch (err) {
        throw toEditGateError(err);
      }
    },
    onSuccess: () => {
      navigate('/tax-profile/update');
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
