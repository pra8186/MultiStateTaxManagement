import type { ReactNode } from 'react';

interface AuthSceneryVisualCardProps {
  illustration: ReactNode;
  /** Selectable label on the artwork (plain text, not part of the SVG). */
  badge?: string;
  compact?: boolean;
}

/** Translucent thumbnail only — marketing copy lives in {@link AuthPageScenery} text blocks. */
export function AuthSceneryVisualCard({
  illustration,
  badge,
  compact = false,
}: AuthSceneryVisualCardProps) {
  return (
    <div
      className={`auth-scenery-card overflow-hidden rounded-xl border border-white/12 bg-navy/30 ${
        compact ? 'auth-scenery-card-compact' : ''
      }`}
      aria-hidden={badge ? undefined : true}
    >
      <div className={`auth-scenery-card-art ${compact ? 'auth-scenery-card-art-compact' : ''}`}>
        <div className="auth-scenery-thumb" aria-hidden="true">
          {illustration}
        </div>
        {badge ? <span className="auth-scenery-card-badge auth-scenery-selectable">{badge}</span> : null}
      </div>
    </div>
  );
}
