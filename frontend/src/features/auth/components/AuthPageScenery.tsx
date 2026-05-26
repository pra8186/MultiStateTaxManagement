import type { ReactNode } from 'react';
import { KeyRound, Lock, Mail, ShieldCheck, UserPlus, MapPin, BarChart3, FileCheck } from 'lucide-react';

import {
  IllustrationDashboard,
  IllustrationEmailVerify,
  IllustrationMultiState,
  IllustrationPasswordReset,
  IllustrationRegistrationSteps,
  IllustrationSecureLock,
  IllustrationSecureProfile,
} from './AuthIllustrations';
import { AuthSceneryVisualCard } from './AuthSceneryVisualCard';

export type AuthSceneryVariant = 'signup' | 'login' | 'forgot-password';

interface AuthPageSceneryProps {
  variant: AuthSceneryVariant;
}

const SCENERY: Record<
  AuthSceneryVariant,
  {
    tagline: string;
    headline: string;
    subhead: string;
    chips: readonly string[];
    features: readonly { icon: typeof MapPin; label: string }[];
    footer: string;
    heroIllus: ReactNode;
    sideIllus: readonly { art: ReactNode; badge: string }[];
  }
> = {
  signup: {
    tagline: 'Registration portal',
    headline: 'Join StateTrack in minutes',
    subhead:
      'Create your account, verify your email, and unlock dashboards built for multi-state professionals.',
    chips: ['Free to start', 'Email verification', 'Secure SSN handling'],
    features: [
      { icon: UserPlus, label: 'Quick profile setup' },
      { icon: Mail, label: 'Verify & go' },
      { icon: FileCheck, label: 'Tax-ready from day one' },
    ],
    footer:
      'Built for consultants, remote workers, and anyone filing in more than one state.',
    heroIllus: <IllustrationRegistrationSteps />,
    sideIllus: [
      { art: <IllustrationEmailVerify />, badge: 'Email verify' },
      { art: <IllustrationSecureProfile />, badge: 'Secure profile' },
    ],
  },
  login: {
    tagline: 'Member sign-in',
    headline: 'Your tax workspace awaits',
    subhead:
      'Sign in to continue tracking work days, reviewing liability, and preparing for state filings.',
    chips: ['Encrypted sessions', 'Real-time data', 'Multi-state view'],
    features: [
      { icon: BarChart3, label: 'Live dashboard' },
      { icon: MapPin, label: 'State-by-state view' },
      { icon: ShieldCheck, label: 'Protected access' },
    ],
    footer: 'Pick up right where you left off—your data syncs across dashboard and work logs.',
    heroIllus: <IllustrationDashboard />,
    sideIllus: [
      { art: <IllustrationMultiState />, badge: 'Multi-state' },
      { art: <IllustrationSecureLock />, badge: 'Secure access' },
    ],
  },
  'forgot-password': {
    tagline: 'Password recovery',
    headline: 'Regain access in a few clicks',
    subhead:
      'Enter your registered email and we will send a secure reset link. Links expire in 15 minutes to keep your account safe.',
    chips: ['15-minute link', 'Email delivery', 'One-time use'],
    features: [
      { icon: Mail, label: 'Inbox delivery' },
      { icon: Lock, label: 'Secure reset' },
      { icon: KeyRound, label: 'Fresh credentials' },
    ],
    footer:
      'Did not request a reset? You can ignore the email—your password will stay unchanged.',
    heroIllus: <IllustrationPasswordReset />,
    sideIllus: [
      { art: <IllustrationSecureLock />, badge: 'Account lock' },
      { art: <IllustrationEmailVerify />, badge: 'Reset email' },
    ],
  },
};

export function AuthPageScenery({ variant }: AuthPageSceneryProps) {
  const { tagline, headline, subhead, chips, features, footer, heroIllus, sideIllus } = SCENERY[variant];

  return (
    <div className="auth-scenery-panel">
      <div className="auth-scenery-text">
        <p className="auth-scenery-tagline">{tagline}</p>
        <p className="auth-scenery-brand">StateTrack</p>
        <h2 className="auth-scenery-headline">{headline}</h2>
        <p className="auth-scenery-subhead">{subhead}</p>
        <ul className="auth-scenery-chips" aria-label="Highlights">
          {chips.map((chip) => (
            <li key={chip} className="auth-scenery-chip-item">
              {chip}
            </li>
          ))}
        </ul>
      </div>

      <div className="auth-scenery-thumbs-row">
        <AuthSceneryVisualCard illustration={heroIllus} />
        {sideIllus.map(({ art, badge }) => (
          <AuthSceneryVisualCard key={badge} illustration={art} badge={badge} compact />
        ))}
      </div>

      <div className="auth-scenery-features-panel">
        <ul className="auth-scenery-features-list">
          {features.map(({ icon: Icon, label }) => (
            <li key={label} className="auth-scenery-feature-item">
              <span className="auth-scenery-feature-icon" aria-hidden>
                <Icon className="h-4 w-4" />
              </span>
              <span className="auth-scenery-feature-label">{label}</span>
            </li>
          ))}
        </ul>
        <p className="auth-scenery-footer-line">{footer}</p>
      </div>
    </div>
  );
}
