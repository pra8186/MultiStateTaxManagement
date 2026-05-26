import type { BracketType } from '@/api/computeApi';

interface FilingBadgeProps {
  belowThreshold: boolean;
  bracketType: BracketType;
}

type Variant = 'filing-required' | 'under-threshold' | 'no-state-tax';

interface VariantStyle {
  label: string;
  className: string;
}

const VARIANT_STYLES: Record<Variant, VariantStyle> = {
  'filing-required': {
    label: 'Filing Required',
    className: 'bg-red/15 text-red ring-1 ring-inset ring-red/30',
  },
  'under-threshold': {
    label: 'Under Threshold',
    className: 'bg-green/15 text-green ring-1 ring-inset ring-green/30',
  },
  'no-state-tax': {
    label: 'No State Tax',
    className: 'bg-text-muted/15 text-text-secondary ring-1 ring-inset ring-text-muted/30',
  },
};

function resolveVariant(belowThreshold: boolean, bracketType: BracketType): Variant {
  if (bracketType === 'NONE') return 'no-state-tax';
  if (belowThreshold) return 'under-threshold';
  return 'filing-required';
}

export function FilingBadge({ belowThreshold, bracketType }: FilingBadgeProps) {
  const variant = resolveVariant(belowThreshold, bracketType);
  const { label, className } = VARIANT_STYLES[variant];
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-medium ${className}`}
    >
      {label}
    </span>
  );
}
