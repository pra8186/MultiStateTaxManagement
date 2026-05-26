import { useMutation, type UseMutationResult } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';

import {
  registerUser,
  type RegisterRequest,
  type RegisterResponse,
  type ApiErrorResponse,
} from '@/api/authApi';
import {
  BACKEND_SERVER_TIMEOUT_MESSAGE,
  getUserFacingApiErrorMessage,
  isBackendUnavailableError,
} from '@/api/client';
import { showErrorToast, showSuccessToast } from '@/lib/appToast';

export type RegisterError = {
  status: number;
  message: string;
  isDuplicateEmail: boolean;
};

function toRegisterError(err: unknown): RegisterError {
  if (isBackendUnavailableError(err)) {
    return {
      status: 0,
      message: BACKEND_SERVER_TIMEOUT_MESSAGE,
      isDuplicateEmail: false,
    };
  }
  if (axios.isAxiosError(err) && err.response?.data) {
    const data = err.response.data;
    if (typeof data === 'object' && data !== null && !Array.isArray(data)) {
      const body = data as ApiErrorResponse;
      const status = err.response.status;
      return {
        status,
        message: body.message ?? 'Something went wrong',
        isDuplicateEmail: status === 409,
      };
    }
  }
  return {
    status: 0,
    message: getUserFacingApiErrorMessage(err),
    isDuplicateEmail: false,
  };
}

export function useRegister(): UseMutationResult<RegisterResponse, RegisterError, RegisterRequest> {
  const navigate = useNavigate();

  return useMutation<RegisterResponse, RegisterError, RegisterRequest>({
    mutationFn: async (payload) => {
      try {
        return await registerUser(payload);
      } catch (err) {
        throw toRegisterError(err);
      }
    },
    onError: (err) => {
      if (err.isDuplicateEmail || err.status === 400) {
        return;
      }
      if (err.message === BACKEND_SERVER_TIMEOUT_MESSAGE) {
        return;
      }
      showErrorToast(err.message);
    },
    onSuccess: (data) => {
      showSuccessToast('Account created. Check your email to verify it.');
      navigate('/check-your-email', { state: { email: data.email } });
    },
  });
}
