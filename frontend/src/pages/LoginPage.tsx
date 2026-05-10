import { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { GoogleLogin, type CredentialResponse } from '@react-oauth/google';
import toast from 'react-hot-toast';
import { useAuth } from '@/providers/AuthContext';
import { isHttpStatus } from '@/api/client';
import { PasswordInput } from '@/components/PasswordInput';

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
    try {
      const u = await login(data.email, data.password);
      const target = u.hasTaxProfile ? from : '/tax-profile';
      navigate(target, { replace: true });
    } catch (error: unknown) {
      if (isHttpStatus(error, 401)) {
        toast.error('Invalid email or password');
      } else if (isHttpStatus(error, 403)) {
        // Email not verified — toast the reason, then bounce to the resend page.
        toast.error('Please verify your email before signing in.');
        navigate('/check-your-email', { state: { email: data.email } });
      } else {
        toast.error('Login failed. Please try again.');
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleGoogleSuccess = async (response: CredentialResponse) => {
    if (!response.credential) {
      toast.error('Google sign-in failed');
      return;
    }
    setIsSubmitting(true);
    try {
      const u = await googleLogin(response.credential);
      const target = u.hasTaxProfile ? from : '/tax-profile';
      navigate(target, { replace: true });
    } catch (error: unknown) {
      if (isHttpStatus(error, 401)) {
        toast.error('No account found for this email. Please register first.');
      } else {
        toast.error('Google sign-in failed. Please try again.');
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-bg-body px-4">
      <div className="w-full max-w-md rounded-2xl bg-bg-card p-8 shadow-xl">
        <div className="mb-8 text-center">
          <h1 className="text-3xl font-bold text-text-primary">Welcome Back</h1>
          <p className="mt-2 text-sm text-text-secondary">Sign in to your account</p>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-5">
          <div>
            <label htmlFor="email" className="mb-1 block text-sm font-medium text-text-primary">
              Email
            </label>
            <input
              id="email"
              type="email"
              autoComplete="email"
              {...register('email')}
              className="w-full rounded-lg border border-border bg-bg-body px-4 py-2.5 text-text-primary placeholder-text-secondary focus:border-accent-light focus:outline-none focus:ring-1 focus:ring-accent-light"
              placeholder="you@example.com"
            />
            {errors.email && (
              <p className="mt-1 text-sm text-red-500">{errors.email.message}</p>
            )}
          </div>

          <div>
            <label htmlFor="password" className="mb-1 block text-sm font-medium text-text-primary">
              Password
            </label>
            <PasswordInput
              id="password"
              autoComplete="current-password"
              {...register('password')}
              className="w-full rounded-lg border border-border bg-bg-body px-4 py-2.5 text-text-primary placeholder-text-secondary focus:border-accent-light focus:outline-none focus:ring-1 focus:ring-accent-light"
              placeholder="Enter your password"
            />
            {errors.password && (
              <p className="mt-1 text-sm text-red-500">{errors.password.message}</p>
            )}
          </div>

          <div className="flex justify-end">
            <Link
              to="/forgot-password"
              className="text-sm font-medium text-accent-light hover:text-accent-dark"
            >
              Forgot password?
            </Link>
          </div>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full rounded-lg bg-accent-light px-4 py-2.5 font-semibold text-white transition-colors hover:bg-accent-dark disabled:cursor-not-allowed disabled:opacity-50"
          >
            {isSubmitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="my-6 flex items-center gap-3">
          <div className="h-px flex-1 bg-border" />
          <span className="text-xs text-text-secondary">OR</span>
          <div className="h-px flex-1 bg-border" />
        </div>

        <div className="flex justify-center">
          <GoogleLogin
            onSuccess={handleGoogleSuccess}
            onError={() => toast.error('Google sign-in failed')}
            theme="outline"
            size="large"
            width="100%"
            text="signin_with"
          />
        </div>

        <p className="mt-6 text-center text-sm text-text-secondary">
          Don&apos;t have an account?{' '}
          <Link to="/signup" className="font-medium text-accent-light hover:underline">
            Sign up
          </Link>
        </p>
      </div>
    </div>
  );
}
