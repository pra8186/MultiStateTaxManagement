import zxcvbn from 'zxcvbn';
import { useMemo } from 'react';

interface PasswordStrengthMeterProps {
  password: string;
}

const STRENGTH_LABELS = ['Very weak', 'Weak', 'Fair', 'Good', 'Strong'] as const;
const STRENGTH_COLORS = ['bg-red', 'bg-red', 'bg-yellow', 'bg-blue', 'bg-green'] as const;

export function PasswordStrengthMeter({ password }: PasswordStrengthMeterProps) {
  const score = useMemo(() => {
    if (!password) return -1;
    return zxcvbn(password).score;
  }, [password]);

  if (score === -1) return null;

  return (
    <div className="mt-1" aria-live="polite">
      <div className="flex gap-1">
        {[0, 1, 2, 3, 4].map((i) => (
          <div
            key={i}
            className={`h-1 flex-1 rounded-sm ${
              i <= score ? STRENGTH_COLORS[score] : 'bg-border'
            }`}
          />
        ))}
      </div>
      <p className="mt-1 text-xs text-text-secondary">
        Password strength: <span className="font-medium">{STRENGTH_LABELS[score]}</span>
      </p>
    </div>
  );
}