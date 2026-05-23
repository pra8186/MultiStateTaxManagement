import { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { GoogleLogin, type CredentialResponse } from '@react-oauth/google';
import { useAuth } from '@/providers/AuthContext';
import { isBackendUnavailableError, isHttpStatus } from '@/api/client';
import { showApiErrorToast, showErrorToast } from '@/lib/appToast';
import { beginGlobalLoading, endGlobalLoading } from '@/lib/globalLoadingStore';
import { PasswordInput } from '@/components/PasswordInput';
import { AuthSplitLayout } from '@/features/auth/components/AuthSplitLayout';
import { AuthFormBody, AuthFormField } from '@/features/auth/components/AuthFormField';

interface LoginFormData {
  email: string;
  password: string;
}

const loginSchema = yup.object({
  email: yup.string().email('Enter a valid email').required('Email is required'),
  password: yup.string().required('Password is required'),
});

export function LoginPage() {
  const { login, googleLogin } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: { pathname: string } })?.from?.pathname ?? '/dashboard';

  const [isSubmitting, setIsSubmitting] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<LoginFormData>({
    resolver: yupResolver(loginSchema),
  });

  const onSubmit = async (data: LoginFormData) => {
    setIsSubmitting(true);
    beginGlobalLoading();
    try {
      const u = await login(data.email, data.password);
      const target = u.hasTaxProfile ? from : '/tax-profile';
      navigate(target, { replace: true });
    } catch (error: unknown) {
      if (isBackendUnavailableError(error)) {
        return;
      }
      if (isHttpStatus(error, 401)) {
        showErrorToast('Invalid email or password');
      } else if (isHttpStatus(error, 403)) {
        showErrorToast('Please verify your email before signing in.');
        navigate('/check-your-email', { state: { email: data.email } });
      } else {
        showApiErrorToast(error, 'Login failed. Please try again.');
      }
    } finally {
      setIsSubmitting(false);
      endGlobalLoading();
    }
  };

  const handleGoogleSuccess = async (response: CredentialResponse) => {
    if (!response.credential) {
      showErrorToast('Google sign-in failed');
      return;
    }
    setIsSubmitting(true);
    beginGlobalLoading();
    try {
      const u = await googleLogin(response.credential);
      const target = u.hasTaxProfile ? from : '/tax-profile';
      navigate(target, { replace: true });
    } catch (error: unknown) {
      if (isBackendUnavailableError(error)) {
        return;
      }
      if (isHttpStatus(error, 401)) {
        showErrorToast('No account found for this email. Please register first.');
      } else {
        showApiErrorToast(error, 'Google sign-in failed. Please try again.');
      }
    } finally {
      setIsSubmitting(false);
      endGlobalLoading();
    }
  };

  return (
    <AuthSplitLayout
      variant="login"
      title="Welcome back"
      subtitle="Sign in to access your tax dashboard, work day entries, and filing insights. Your session is encrypted and protected."
      footer={
        <p className="w-full text-center text-sm text-text-secondary">
          Don&apos;t have an account?{' '}
          <Link to="/signup" className="link-brand font-semibold">
            Sign up
          </Link>
        </p>
      }
    >
      <AuthFormBody>
        <form onSubmit={handleSubmit(onSubmit)} className="auth-form">
          <AuthFormField id="email" label="Email address" error={errors.email?.message}>
            <input
              id="email"
              type="email"
              autoComplete="email"
              {...register('email')}
              className="input-field w-full"
              placeholder="you@example.com"
            />
          </AuthFormField>

          <AuthFormField id="password" label="Password" error={errors.password?.message}>
            <PasswordInput
              id="password"
              autoComplete="current-password"
              {...register('password')}
              className="input-field w-full"
              placeholder="Enter your password"
            />
          </AuthFormField>

          <div className="flex w-full justify-end">
            <Link to="/forgot-password" className="link-brand text-sm">
              Forgot password?
            </Link>
          </div>

          <div className="auth-form-actions">
            <button type="submit" disabled={isSubmitting} className="btn-primary w-full py-3">
              {isSubmitting ? 'Signing in...' : 'Sign in'}
            </button>
          </div>
        </form>

        <div className="flex w-full items-center gap-3">
          <div className="h-px flex-1 bg-border" />
          <span className="shrink-0 text-xs font-semibold uppercase tracking-wider text-text-muted">
            Or
          </span>
          <div className="h-px flex-1 bg-border" />
        </div>

        <div className="flex w-full justify-center">
          <GoogleLogin
            onSuccess={handleGoogleSuccess}
            onError={() => showErrorToast('Google sign-in failed')}
            theme="outline"
            size="large"
            text="signin_with"
          />
        </div>
      </AuthFormBody>
    </AuthSplitLayout>
  );
}
