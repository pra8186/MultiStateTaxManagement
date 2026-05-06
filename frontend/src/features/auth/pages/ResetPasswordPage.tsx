import { yupResolver } from '@hookform/resolvers/yup';
import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import * as yup from 'yup';

import { resetPassword } from '@/api/passwordResetApi';
import { getApiErrorMessage } from '@/api/client';
import { PasswordInput } from '@/components/PasswordInput';

import { AuthLayout } from '../AuthLayout';
import { PasswordStrengthMeter } from '../components/PasswordStrengthMeter';

interface ResetPasswordFormValues {
  newPassword: string;
  confirmPassword: string;
}

const schema: yup.ObjectSchema<ResetPasswordFormValues> = yup.object({
  newPassword: yup
    .string()
    .required('Password is required')
    .min(8, 'Password must be at least 8 characters'),
  confirmPassword: yup
    .string()
    .required('Please confirm your password')
    .oneOf([yup.ref('newPassword')], 'Passwords do not match'),
});

const REDIRECT_SECONDS = 3;

export function ResetPasswordPage() {
  const [searchParams] = useSearchParams();
  const token = searchParams.get('token') ?? '';
  const navigate = useNavigate();

  const [serverError, setServerError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);
  const [countdown, setCountdown] = useState(REDIRECT_SECONDS);

  const {
    register,
    handleSubmit,
    watch,
    formState: { errors, isSubmitting },
  } = useForm<ResetPasswordFormValues>({
    resolver: yupResolver(schema),
    mode: 'onTouched',
  });

  const newPassword = watch('newPassword') ?? '';

  useEffect(() => {
    if (!success) return;
    if (countdown <= 0) {
      navigate('/login', { replace: true });
      return;
    }
    const timer = window.setTimeout(() => setCountdown((c) => c - 1), 1000);
    return () => window.clearTimeout(timer);
  }, [success, countdown, navigate]);

  const onSubmit = handleSubmit(async (values) => {
    setServerError(null);
    try {
      await resetPassword({ token, newPassword: values.newPassword });
      setSuccess(true);
    } catch (err) {
      setServerError(
        getApiErrorMessage(err) ?? 'Could not reset password. The link may be invalid or expired.',
      );
    }
  });

  if (!token) {
    return (
      <AuthLayout title="Invalid reset link">
        <p className="text-sm text-text-secondary">
          This reset link is missing its token. Request a new link to continue.
        </p>
        <Link
          to="/forgot-password"
          className="mt-6 inline-block text-sm font-medium text-accent-light hover:text-accent"
        >
          Request a new link
        </Link>
      </AuthLayout>
    );
  }

  if (success) {
    return (
      <AuthLayout title="Password reset!">
        <p className="text-sm text-text-secondary">
          Your password has been updated. Redirecting to sign in in{' '}
          <span className="font-medium text-text-primary">{countdown}</span>{' '}
          {countdown === 1 ? 'second' : 'seconds'}…
        </p>
        <Link
          to="/login"
          className="mt-6 inline-block text-sm font-medium text-accent-light hover:text-accent"
        >
          Go now
        </Link>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout title="Choose a new password" subtitle="The link expires 15 minutes after request.">
      <form onSubmit={onSubmit} noValidate className="space-y-4">
        <div>
          <label htmlFor="newPassword" className="block text-sm font-medium text-text-primary">
            New password
          </label>
          <PasswordInput
            id="newPassword"
            autoComplete="new-password"
            aria-invalid={errors.newPassword ? 'true' : 'false'}
            {...register('newPassword')}
            className="mt-1 block w-full rounded border border-border bg-bg-input px-3 py-2 text-sm text-text-primary focus:border-accent focus:outline-none focus:ring-1 focus:ring-accent"
          />
          <div className="mt-2">
            <PasswordStrengthMeter password={newPassword} />
          </div>
          {errors.newPassword && (
            <p role="alert" className="mt-1 text-xs text-red">
              {errors.newPassword.message}
            </p>
          )}
        </div>

        <div>
          <label htmlFor="confirmPassword" className="block text-sm font-medium text-text-primary">
            Confirm password
          </label>
          <PasswordInput
            id="confirmPassword"
            autoComplete="new-password"
            aria-invalid={errors.confirmPassword ? 'true' : 'false'}
            {...register('confirmPassword')}
            className="mt-1 block w-full rounded border border-border bg-bg-input px-3 py-2 text-sm text-text-primary focus:border-accent focus:outline-none focus:ring-1 focus:ring-accent"
          />
          {errors.confirmPassword && (
            <p role="alert" className="mt-1 text-xs text-red">
              {errors.confirmPassword.message}
            </p>
          )}
        </div>

        {serverError && (
          <p role="alert" className="text-xs text-red">
            {serverError}
          </p>
        )}

        <button
          type="submit"
          disabled={isSubmitting}
          className={`w-full rounded px-3 py-2 text-sm font-medium text-white ${
            isSubmitting
              ? 'cursor-not-allowed bg-accent-dark opacity-60'
              : 'bg-accent hover:bg-accent-dark'
          }`}
        >
          {isSubmitting ? 'Resetting…' : 'Reset password'}
        </button>
      </form>
    </AuthLayout>
  );
}
