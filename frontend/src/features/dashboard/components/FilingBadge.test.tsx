import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';

import { FilingBadge } from './FilingBadge';

describe('FilingBadge', () => {
  it('shows "Filing Required" when below threshold is false and bracket type is not NONE', () => {
    render(<FilingBadge belowThreshold={false} bracketType="MARGINAL" />);
    expect(screen.getByText('Filing Required')).toBeInTheDocument();
  });

  it('shows "Under Threshold" when below threshold is true', () => {
    render(<FilingBadge belowThreshold={true} bracketType="MARGINAL" />);
    expect(screen.getByText('Under Threshold')).toBeInTheDocument();
  });

  it('shows "No State Tax" when bracket type is NONE', () => {
    render(<FilingBadge belowThreshold={false} bracketType="NONE" />);
    expect(screen.getByText('No State Tax')).toBeInTheDocument();
  });

  it('prefers "No State Tax" over "Under Threshold" when bracket is NONE', () => {
    render(<FilingBadge belowThreshold={true} bracketType="NONE" />);
    expect(screen.getByText('No State Tax')).toBeInTheDocument();
    expect(screen.queryByText('Under Threshold')).not.toBeInTheDocument();
  });
});
