import { yupResolver } from '@hookform/resolvers/yup';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link } from 'react-router-dom';
import * as yup from 'yup';

import { forgotPassword } from '@/api/passwordResetApi';

import { AuthLayout } from '../AuthLayout';

interface ForgotPasswordFormValues {
  email: string;
}

const schema: yup.ObjectSchema<ForgotPasswordFormValues> = yup.object({
  email: yup
    .string()
    .trim()
    .required('Email is required')
    .email('Enter a valid email address'),
});

export function ForgotPasswordPage() {
  const [submitted, setSubmitted] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<ForgotPasswordFormValues>({
    resolver: yupResolver(schema),
    mode: 'onTouched',
  });

  const onSubmit = handleSubmit(async (values) => {
    setServerError(null);
    try {
      await forgotPassword({ email: values.email });
      setSubmitted(true);
    } catch {
      setServerError('Something went wrong. Please try again in a moment.');
    }
  });

  if (submitted) {
    return (
      <AuthLayout title="Check your inbox">
        <p className="text-sm text-text-secondary">
          Password reset link has been sent to your registered email id. The link expires in 15
          minutes.
        </p>
        <Link
          to="/login"
          className="mt-6 inline-block text-sm font-medium text-accent-light hover:text-accent"
        >
          Back to sign in
        </Link>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout
      title="Forgot password"
      subtitle="Enter the email associated with your account and we'll send you a reset link."
    >
      <form onSubmit={onSubmit} noValidate className="space-y-4">
        <div>
          <label htmlFor="email" className="block text-sm font-medium text-text-primary">
            Email
          </label>
          <input
            id="email"
            type="email"
            autoComplete="email"
            aria-invalid={errors.email ? 'true' : 'false'}
            {...register('email')}
            className="mt-1 block w-full rounded border border-border bg-bg-input px-3 py-2 text-sm text-text-primary placeholder:text-text-muted focus:border-accent focus:outline-none focus:ring-1 focus:ring-accent"
            placeholder="you@example.com"
          />
          {errors.email && (
            <p role="alert" className="mt-1 text-xs text-red">
              {errors.email.message}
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
          {isSubmitting ? 'Sending…' : 'Send reset link'}
        </button>

        <Link
          to="/login"
          className="block text-center text-sm text-text-secondary hover:text-text-primary"
        >
          Back to sign in
        </Link>
      </form>
    </AuthLayout>
  );
}
