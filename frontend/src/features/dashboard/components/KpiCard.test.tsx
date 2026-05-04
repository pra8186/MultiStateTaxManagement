import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';

import { KpiCard } from './KpiCard';

describe('KpiCard', () => {
  it('renders the label and value', () => {
    render(<KpiCard label="Total tax" value="$1,234" />);
    expect(screen.getByText('Total tax')).toBeInTheDocument();
    expect(screen.getByText('$1,234')).toBeInTheDocument();
  });

  it('renders an optional hint when provided', () => {
    render(<KpiCard label="Home state" value="CA" hint="California" />);
    expect(screen.getByText('California')).toBeInTheDocument();
  });

  it('omits the hint element when not provided', () => {
    render(<KpiCard label="Days" value={42} />);
    expect(screen.queryByText('California')).not.toBeInTheDocument();
  });
});
