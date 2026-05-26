import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import { MemoryRouter } from 'react-router-dom';

import { SideNav } from './SideNav';

function renderNav() {
  return render(
    <MemoryRouter initialEntries={['/dashboard']}>
      <SideNav />
    </MemoryRouter>,
  );
}

describe('SideNav', () => {
  it('renders all four primary navigation links', () => {
    renderNav();
    expect(screen.getByRole('link', { name: /dashboard/i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /work day entry/i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /reports/i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /alerts & notifications/i })).toBeInTheDocument();
  });

  it('exposes a mobile toggle button labelled for screen readers', () => {
    renderNav();
    expect(screen.getByRole('button', { name: /open navigation/i })).toBeInTheDocument();
  });
});
