import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { AxiosError } from 'axios';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';

vi.mock('@/api/passwordResetApi', () => ({
  forgotPassword: vi.fn(),
  resetPassword: vi.fn(),
}));

import { BACKEND_SERVER_TIMEOUT_MESSAGE } from '@/api/client';
import { forgotPassword } from '@/api/passwordResetApi';

import { ForgotPasswordPage } from './ForgotPasswordPage';

const mockForgot = vi.mocked(forgotPassword);

function renderPage() {
  return render(
    <MemoryRouter>
      <ForgotPasswordPage />
    </MemoryRouter>,
  );
}

describe('ForgotPasswordPage', () => {
  beforeEach(() => {
    mockForgot.mockReset();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('shows a validation error when the email is malformed', async () => {
    const user = userEvent.setup();
    renderPage();

    await user.type(screen.getByRole('textbox', { name: /registered email/i }), 'not-an-email');
    await user.click(screen.getByRole('button', { name: /send reset link/i }));

    expect(await screen.findByText(/valid email/i)).toBeInTheDocument();
    expect(mockForgot).not.toHaveBeenCalled();
  });

  it('calls the API and shows the success message on submit', async () => {
    mockForgot.mockResolvedValue({ message: 'ok' });
    const user = userEvent.setup();
    renderPage();

    await user.type(screen.getByRole('textbox', { name: /registered email/i }), 'test@example.com');
    await user.click(screen.getByRole('button', { name: /send reset link/i }));

    expect(
      await screen.findByText(/password reset link has been sent to your registered email/i),
    ).toBeInTheDocument();
    expect(mockForgot).toHaveBeenCalledWith({ email: 'test@example.com' });
  });

  it('surfaces a generic error if the API call fails', async () => {
    mockForgot.mockRejectedValue(new Error(''));
    const user = userEvent.setup();
    renderPage();

    await user.type(screen.getByRole('textbox', { name: /registered email/i }), 'test@example.com');
    await user.click(screen.getByRole('button', { name: /send reset link/i }));

    expect(await screen.findByText(/something went wrong/i)).toBeInTheDocument();
  });

  it('shows backend timeout message when the server is unavailable', async () => {
    const err = new AxiosError('Network Error', 'ERR_NETWORK');
    err.isAxiosError = true;
    mockForgot.mockRejectedValue(err);
    const user = userEvent.setup();
    renderPage();

    await user.type(screen.getByRole('textbox', { name: /registered email/i }), 'test@example.com');
    await user.click(screen.getByRole('button', { name: /send reset link/i }));

    expect(await screen.findByText(BACKEND_SERVER_TIMEOUT_MESSAGE)).toBeInTheDocument();
  });
});
