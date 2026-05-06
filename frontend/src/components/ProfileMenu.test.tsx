import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';

import { ProfileMenu } from './ProfileMenu';
import type { AuthUser } from '@/api/authApi';

const mockUser: AuthUser = {
  userId: 'u-1',
  email: 'alice@example.com',
  firstName: 'Alice',
  lastName: 'Demo',
  hasTaxProfile: false,
};

vi.mock('@/providers/AuthContext', () => ({
  useAuth: () => ({
    user: mockUser,
    isAuthenticated: true,
    isLoading: false,
    login: vi.fn(),
    googleLogin: vi.fn(),
    logout: vi.fn().mockResolvedValue(undefined),
    refresh: vi.fn().mockResolvedValue(undefined),
  }),
}));

function renderMenu() {
  return render(
    <MemoryRouter>
      <ProfileMenu />
    </MemoryRouter>,
  );
}

describe('ProfileMenu', () => {
  it('rendersMyTaxProfileLink', async () => {
    const user = userEvent.setup();
    renderMenu();
    await user.click(screen.getByRole('button', { name: /profile menu/i }));
    expect(screen.getByRole('link', { name: /my tax profile/i })).toHaveAttribute('href', '/tax-profile');
  });

  it('clickingMyTaxProfile_closesDropdown', async () => {
    const user = userEvent.setup();
    renderMenu();
    await user.click(screen.getByRole('button', { name: /profile menu/i }));
    const link = screen.getByRole('link', { name: /my tax profile/i });
    await user.click(link);
    // After click, dropdown should be closed — Sign out button should not be visible.
    expect(screen.queryByRole('button', { name: /sign out/i })).not.toBeInTheDocument();
  });
});