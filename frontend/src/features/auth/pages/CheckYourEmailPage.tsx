import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { resendVerificationEmail } from '@/api/authApi';
import { isBackendUnavailableError } from '@/api/client';
import { showApiErrorToast, showSuccessToast } from '@/lib/appToast';

import { AuthLayout } from '../AuthLayout';

const RESEND_COOLDOWN_SECONDS = 60;

export function CheckYourEmailPage() {
  const location = useLocation();
  const email = (location.state as { email?: string } | null)?.email ?? '';

  const [cooldown, setCooldown] = useState(RESEND_COOLDOWN_SECONDS);
  const [resending, setResending] = useState(false);

  useEffect(() => {
    if (cooldown <= 0) return;
    const timer = window.setInterval(() => {
      setCooldown((s) => (s > 0 ? s - 1 : 0));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [cooldown]);

  const handleResend = async () => {
    if (!email || cooldown > 0 || resending) return;
    setResending(true);
    try {
      await resendVerificationEmail(email);
      showSuccessToast('Verification email sent. Check your inbox.');
      setCooldown(RESEND_COOLDOWN_SECONDS);
    } catch (err: unknown) {
      if (!isBackendUnavailableError(err)) {
        showApiErrorToast(err, 'Could not resend the email. Please try again.');
      }
    } finally {
      setResending(false);
    }
  };

  return (
    <AuthLayout
      title="Check your inbox"
      subtitle={
        email
          ? `We sent a verification link to ${email}. The link expires in 24 hours.`
          : 'We sent a verification link to your email. The link expires in 24 hours.'
      }
    >
      <p className="text-sm text-text-secondary">
        Click the link in your email to verify your account, then sign in.
      </p>

      <div className="mt-6 space-y-3">
        <button
          type="button"
          onClick={handleResend}
          disabled={!email || cooldown > 0 || resending}
          className={`w-full rounded px-3 py-2 text-sm font-medium text-white ${
            !email || cooldown > 0 || resending
              ? 'cursor-not-allowed bg-accent-dark opacity-60'
              : 'bg-accent hover:bg-accent-dark'
          }`}
        >
          {resending
            ? 'Sending…'
            : cooldown > 0
              ? `Resend in ${cooldown}s`
              : 'Resend verification email'}
        </button>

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