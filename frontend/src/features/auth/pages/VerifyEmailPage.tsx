import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';

import { verifyEmail } from '@/api/authApi';

import { AuthLayout } from '../AuthLayout';

type Status = 'verifying' | 'success' | 'expired' | 'invalid';

const REDIRECT_DELAY_MS = 3000;

export function VerifyEmailPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const token = searchParams.get('token');

  const [status, setStatus] = useState<Status>(token ? 'verifying' : 'invalid');
  const calledRef = useRef(false);

  useEffect(() => {
    if (!token || calledRef.current) return;
    // React 18 StrictMode runs effects twice in dev; guard so we hit the API once.
    calledRef.current = true;

    verifyEmail(token)
      .then(() => setStatus('success'))
      .catch(() => {
        // Backend returns 400 with "expired" wording for expired tokens, generic
        // wording for tampered/invalid ones. We show a single "this link is no
        // longer valid" message either way and offer the resend path.
        setStatus('expired');
      });
  }, [token]);

  useEffect(() => {
    if (status !== 'success') return;
    const t = window.setTimeout(() => navigate('/login', { replace: true }), REDIRECT_DELAY_MS);
    return () => window.clearTimeout(t);
  }, [status, navigate]);

  if (status === 'verifying') {
    return (
      <AuthLayout title="Verifying your email…">
        <p className="text-sm text-text-secondary">
          Hang tight — this only takes a moment.
        </p>
      </AuthLayout>
    );
  }

  if (status === 'success') {
    return (
      <AuthLayout
        title="Email verified"
        subtitle="Your email has been verified. Redirecting you to sign in…"
      >
        <Link
          to="/login"
          className="mt-4 inline-block text-sm font-medium text-accent-light hover:text-accent"
        >
          Go to sign in now
        </Link>
      </AuthLayout>
    );
  }

  if (status === 'expired') {
    return (
      <AuthLayout
        title="This link is no longer valid"
        subtitle="The verification link is invalid or has expired. Request a new one to continue."
      >
        <div className="space-y-3">
          <Link
            to="/check-your-email"
            className="block w-full rounded bg-accent px-3 py-2 text-center text-sm font-medium text-white hover:bg-accent-dark"
          >
            Resend verification email
          </Link>
          <Link
            to="/login"
            className="block text-center text-sm text-text-secondary hover:text-text-primary"
          >
            Back to sign in
          </Link>
        </div>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout
      title="Invalid link"
      subtitle="This verification link is missing or malformed."
    >
      <Link
        to="/signup"
        className="mt-4 inline-block text-sm font-medium text-accent-light hover:text-accent"
      >
        Go to sign up
      </Link>
    </AuthLayout>
  );
}