import { useMutation, type UseMutationResult } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import toast from 'react-hot-toast';

import {
  registerUser,
  type RegisterRequest,
  type RegisterResponse,
  type ApiErrorResponse,
} from '@/api/authApi';

export type RegisterError = {
  status: number;
  message: string;
  isDuplicateEmail: boolean;
};

function toRegisterError(err: unknown): RegisterError {
  if (axios.isAxiosError(err) && err.response?.data) {
    const body = err.response.data as ApiErrorResponse;
    const status = err.response.status;
    return {
      status,
      message: body.message ?? 'Something went wrong',
      isDuplicateEmail: status === 409,
    };
  }
  return {
    status: 0,
    message: 'Network error. Please check your connection and try again.',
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
      // Field-specific errors (duplicate email, 400 validation) are surfaced
      // inline by the form. Only toast for non-field-specific failures.
      if (!err.isDuplicateEmail && err.status !== 400) {
        toast.error(err.message);
      }
    },
    onSuccess: (data) => {
      toast.success('Account created. Check your email to verify it.');
      navigate('/check-your-email', { state: { email: data.email } });
    },
  });
}