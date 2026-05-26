import { yupResolver } from '@hookform/resolvers/yup';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link } from 'react-router-dom';
import { Mail } from 'lucide-react';
import * as yup from 'yup';

import { forgotPassword } from '@/api/passwordResetApi';
import {
  BACKEND_SERVER_TIMEOUT_MESSAGE,
  getUserFacingApiErrorMessage,
  isBackendUnavailableError,
} from '@/api/client';
import { beginGlobalLoading, endGlobalLoading } from '@/lib/globalLoadingStore';
import { AuthFormBody, AuthFormField } from '../components/AuthFormField';
import { AuthSplitLayout } from '../components/AuthSplitLayout';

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
    beginGlobalLoading();
    try {
      await forgotPassword({ email: values.email });
      setSubmitted(true);
    } catch (err) {
      if (isBackendUnavailableError(err)) {
        setServerError(BACKEND_SERVER_TIMEOUT_MESSAGE);
        return;
      }
      setServerError(
        getUserFacingApiErrorMessage(err, 'Something went wrong. Please try again in a moment.'),
      );
    } finally {
      endGlobalLoading();
    }
  });

  if (submitted) {
    return (
      <AuthSplitLayout
        variant="forgot-password"
        title="Check your inbox"
        subtitle="Password reset link has been sent to your registered email. The link expires in 15 minutes."
        footer={
          <Link to="/login" className="link-brand inline-block text-sm font-semibold">
            Back to sign in
          </Link>
        }
      >
        <AuthFormBody>
          <p className="auth-prose text-sm">
            If you do not see the message within a few minutes, check your spam folder or request
            another link from the sign-in page.
          </p>
        </AuthFormBody>
      </AuthSplitLayout>
    );
  }

  return (
    <AuthSplitLayout
      variant="forgot-password"
      title="Forgot password"
      subtitle="Enter the email associated with your StateTrack account. We will send a secure reset link that expires in 15 minutes."
      footer={
        <p className="w-full text-center text-sm text-text-secondary">
          Remember your password?{' '}
          <Link to="/login" className="link-brand font-semibold">
            Back to sign in
          </Link>
        </p>
      }
    >
      <AuthFormBody>
        <form onSubmit={onSubmit} noValidate className="auth-form">
          <AuthFormField
            id="email"
            label={
              <span className="inline-flex items-center gap-2">
                <span>Registered email</span>
                <Mail className="h-3.5 w-3.5 shrink-0 text-text-muted" aria-hidden />
              </span>
            }
            error={errors.email?.message}
            hint="Use the same address you used when creating your account."
          >
            <input
              id="email"
              type="email"
              autoComplete="email"
              aria-invalid={errors.email ? 'true' : 'false'}
              {...register('email')}
              className="input-field w-full"
              placeholder="you@example.com"
            />
          </AuthFormField>

          {serverError ? (
            <p role="alert" className="auth-error">
              {serverError}
            </p>
          ) : null}

          <div className="auth-form-actions">
            <button type="submit" disabled={isSubmitting} className="btn-primary w-full py-3">
              {isSubmitting ? 'Sending…' : 'Send reset link'}
            </button>
          </div>
        </form>
      </AuthFormBody>
    </AuthSplitLayout>
  );
}
