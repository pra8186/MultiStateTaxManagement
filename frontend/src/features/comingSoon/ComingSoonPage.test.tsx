import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';

import { ComingSoonPage } from './ComingSoonPage';

describe('ComingSoonPage', () => {
  it('renders the feature name and a coming-soon message', () => {
    render(<ComingSoonPage feature="Reports" />);
    expect(screen.getByRole('heading', { name: /reports/i })).toBeInTheDocument();
    expect(screen.getByText(/coming soon/i)).toBeInTheDocument();
  });
});
