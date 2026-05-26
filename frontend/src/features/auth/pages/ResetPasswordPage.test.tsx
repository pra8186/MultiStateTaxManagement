import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';

vi.mock('@/api/passwordResetApi', () => ({
  forgotPassword: vi.fn(),
  resetPassword: vi.fn(),
}));

import { resetPassword } from '@/api/passwordResetApi';

import { ResetPasswordPage } from './ResetPasswordPage';

const mockReset = vi.mocked(resetPassword);

function renderAt(initialPath: string) {
  return render(
    <MemoryRouter initialEntries={[initialPath]}>
      <Routes>
        <Route path="/reset-password" element={<ResetPasswordPage />} />
        <Route path="/login" element={<div>Sign in</div>} />
        <Route path="/forgot-password" element={<div>Forgot</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('ResetPasswordPage', () => {
  beforeEach(() => {
    mockReset.mockReset();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    vi.useRealTimers();
  });

  it('shows the missing-token state when no token is in the URL', () => {
    renderAt('/reset-password');
    expect(screen.getByText(/invalid reset link/i)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /request a new link/i })).toBeInTheDocument();
  });

  it('rejects passwords shorter than 8 characters before calling the API', async () => {
    const user = userEvent.setup();
    renderAt('/reset-password?token=abc');

    await user.type(screen.getByLabelText(/^new password$/i), 'short');
    await user.type(screen.getByLabelText(/^confirm password$/i), 'short');
    await user.click(screen.getByRole('button', { name: /reset password/i }));

    expect(
      await screen.findByText(/at least 8 characters/i),
    ).toBeInTheDocument();
    expect(mockReset).not.toHaveBeenCalled();
  });

  it('rejects mismatched passwords', async () => {
    const user = userEvent.setup();
    renderAt('/reset-password?token=abc');

    await user.type(screen.getByLabelText(/^new password$/i), 'Strong#1Pass');
    await user.type(screen.getByLabelText(/^confirm password$/i), 'Different#1Pass');
    await user.click(screen.getByRole('button', { name: /reset password/i }));

    expect(await screen.findByText(/do not match/i)).toBeInTheDocument();
    expect(mockReset).not.toHaveBeenCalled();
  });

  it('submits a valid request and shows the success screen with a countdown', async () => {
    mockReset.mockResolvedValue({ message: 'ok' });
    const user = userEvent.setup();
    renderAt('/reset-password?token=tok');

    await user.type(screen.getByLabelText(/^new password$/i), 'Strong#1Pass');
    await user.type(screen.getByLabelText(/^confirm password$/i), 'Strong#1Pass');
    await user.click(screen.getByRole('button', { name: /reset password/i }));

    expect(await screen.findByText(/password reset!/i)).toBeInTheDocument();
    expect(screen.getByText(/redirecting to sign in/i)).toBeInTheDocument();
    expect(mockReset).toHaveBeenCalledWith({ token: 'tok', newPassword: 'Strong#1Pass' });
  });
});
