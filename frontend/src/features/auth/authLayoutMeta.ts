import type { AuthSceneryVariant } from './components/AuthPageScenery';

export const AUTH_VARIANT_META: Record<
  AuthSceneryVariant,
  { portal: string; formLabel: string }
> = {
  signup: { portal: 'Registration portal', formLabel: 'Create account' },
  login: { portal: 'Member sign-in', formLabel: 'Sign in' },
  'forgot-password': { portal: 'Password recovery', formLabel: 'Reset password' },
};
