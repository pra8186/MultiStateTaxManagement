import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import type { ReactNode } from 'react';

vi.mock('@/api/authApi', () => ({
  registerUser: vi.fn(),
}));

import { registerUser } from '@/api/authApi';
import { RegisterForm } from './RegisterForm';

const mockedRegisterUser = vi.mocked(registerUser);

function renderWithProviders(ui: ReactNode) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter>{ui}</MemoryRouter>
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  mockedRegisterUser.mockReset();
});

afterEach(() => {
  vi.restoreAllMocks();
});

async function fillValidForm(user: ReturnType<typeof userEvent.setup>) {
  await user.type(screen.getByLabelText(/first name/i), 'Alice');
  await user.type(screen.getByLabelText(/last name/i), 'Smith');
  await user.type(screen.getByLabelText(/email/i), 'alice@example.com');
  await user.type(screen.getByLabelText(/^password$/i), 'password123');
  await user.type(screen.getByLabelText(/social security number/i), '123456789');
}

describe('RegisterForm', () => {
  it('submit_validValues_callsRegister', async () => {
    mockedRegisterUser.mockResolvedValue({
      userId: 'u-1',
      email: 'alice@example.com',
      firstName: 'Alice',
      lastName: 'Smith',
      role: 'USER',
      createdAt: '2026-05-04T00:00:00Z',
    });

    const user = userEvent.setup();
    renderWithProviders(<RegisterForm />);
    await fillValidForm(user);
    await user.click(screen.getByRole('button', { name: /create account/i }));

    await vi.waitFor(() => {
      expect(mockedRegisterUser).toHaveBeenCalledTimes(1);
    });
    expect(mockedRegisterUser).toHaveBeenCalledWith({
      firstName: 'Alice',
      lastName: 'Smith',
      email: 'alice@example.com',
      password: 'password123',
      ssn: '123456789',
    });
  });

  it('showsInlineError_whenEmailInvalid', async () => {
    const user = userEvent.setup();
    renderWithProviders(<RegisterForm />);
    await user.type(screen.getByLabelText(/first name/i), 'Alice');
    await user.type(screen.getByLabelText(/last name/i), 'Smith');
    await user.type(screen.getByLabelText(/email/i), 'not-an-email');
    await user.type(screen.getByLabelText(/^password$/i), 'password123');
    await user.type(screen.getByLabelText(/social security number/i), '123456789');
    await user.click(screen.getByRole('button', { name: /create account/i }));

    expect(await screen.findByText(/valid email address/i)).toBeInTheDocument();
    expect(mockedRegisterUser).not.toHaveBeenCalled();
  });

  it('showsInlineError_whenPasswordTooShort', async () => {
    const user = userEvent.setup();
    renderWithProviders(<RegisterForm />);
    await user.type(screen.getByLabelText(/first name/i), 'Alice');
    await user.type(screen.getByLabelText(/last name/i), 'Smith');
    await user.type(screen.getByLabelText(/email/i), 'alice@example.com');
    await user.type(screen.getByLabelText(/^password$/i), 'abc');
    await user.type(screen.getByLabelText(/social security number/i), '123456789');
    await user.click(screen.getByRole('button', { name: /create account/i }));

    expect(await screen.findByText(/at least 8 characters/i)).toBeInTheDocument();
    expect(mockedRegisterUser).not.toHaveBeenCalled();
  });

  it('formatsSsn_asUserTypes', async () => {
    const user = userEvent.setup();
    renderWithProviders(<RegisterForm />);
    const ssnInput = screen.getByLabelText(/social security number/i) as HTMLInputElement;
    await user.type(ssnInput, '123456789');
    expect(ssnInput.value).toBe('123-45-6789');
  });

  it('disablesSubmitButton_whilePending', async () => {
    let resolveFn!: (v: Awaited<ReturnType<typeof registerUser>>) => void;
    mockedRegisterUser.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolveFn = resolve;
        }),
    );

    const user = userEvent.setup();
    renderWithProviders(<RegisterForm />);
    await fillValidForm(user);

    const submit = screen.getByRole('button', { name: /create account/i });
    await user.click(submit);

    const pending = await screen.findByRole('button', { name: /creating account/i });
    expect(pending).toBeDisabled();

    resolveFn({
      userId: 'u-1',
      email: 'alice@example.com',
      firstName: 'Alice',
      lastName: 'Smith',
      role: 'USER',
      createdAt: '2026-05-04T00:00:00Z',
    });
  });
});