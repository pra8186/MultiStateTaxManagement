import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';

import { LoginPage } from './LoginPage';
import type { AuthUser } from '@/api/authApi';

const navigateMock = vi.fn();

vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual<typeof import('react-router-dom')>('react-router-dom');
  return {
    ...actual,
    useNavigate: () => navigateMock,
  };
});

const loginMock = vi.fn<(email: string, password: string) => Promise<AuthUser>>();
const googleLoginMock = vi.fn<(idToken: string) => Promise<AuthUser>>();

vi.mock('@/providers/AuthContext', () => ({
  useAuth: () => ({
    user: null,
    isAuthenticated: false,
    isLoading: false,
    login: loginMock,
    googleLogin: googleLoginMock,
    logout: vi.fn(),
    refresh: vi.fn(),
  }),
}));

vi.mock('@react-oauth/google', () => ({
  GoogleLogin: () => <div data-testid="google-login-stub" />,
}));

function renderPage(initialEntries: { pathname: string; state?: unknown }[] = [{ pathname: '/login' }]) {
  return render(
    <MemoryRouter initialEntries={initialEntries}>
      <LoginPage />
    </MemoryRouter>,
  );
}

beforeEach(() => {
  navigateMock.mockReset();
  loginMock.mockReset();
  googleLoginMock.mockReset();
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe('LoginPage', () => {
  it('submit_userWithoutTaxProfile_navigatesToTaxProfile', async () => {
    loginMock.mockResolvedValue({
      userId: 'u-1',
      email: 'a@b.com',
      firstName: 'A',
      lastName: 'B',
      hasTaxProfile: false,
    });

    const user = userEvent.setup();
    renderPage();
    await user.type(screen.getByLabelText(/email/i), 'a@b.com');
    await user.type(screen.getByLabelText(/^password$/i), 'Password123');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(navigateMock).toHaveBeenCalledWith('/tax-profile', { replace: true });
  });

  it('submit_userWithTaxProfile_navigatesToDashboard', async () => {
    loginMock.mockResolvedValue({
      userId: 'u-1',
      email: 'a@b.com',
      firstName: 'A',
      lastName: 'B',
      hasTaxProfile: true,
    });

    const user = userEvent.setup();
    renderPage();
    await user.type(screen.getByLabelText(/email/i), 'a@b.com');
    await user.type(screen.getByLabelText(/^password$/i), 'Password123');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(navigateMock).toHaveBeenCalledWith('/dashboard', { replace: true });
  });

  it('submit_userWithTaxProfileAndFromState_navigatesToFromLocation', async () => {
    loginMock.mockResolvedValue({
      userId: 'u-1',
      email: 'a@b.com',
      firstName: 'A',
      lastName: 'B',
      hasTaxProfile: true,
    });

    const user = userEvent.setup();
    renderPage([{ pathname: '/login', state: { from: { pathname: '/reports' } } }]);
    await user.type(screen.getByLabelText(/email/i), 'a@b.com');
    await user.type(screen.getByLabelText(/^password$/i), 'Password123');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(navigateMock).toHaveBeenCalledWith('/reports', { replace: true });
  });
});