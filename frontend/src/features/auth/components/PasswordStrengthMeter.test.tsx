import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';

import { PasswordStrengthMeter } from './PasswordStrengthMeter';

describe('PasswordStrengthMeter', () => {
  it('rendersNothing_whenPasswordEmpty', () => {
    const { container } = render(<PasswordStrengthMeter password="" />);
    expect(container).toBeEmptyDOMElement();
  });

  it('showsWeakLabel_forSimplePassword', () => {
    render(<PasswordStrengthMeter password="abc" />);
    expect(screen.getByText(/password strength/i)).toBeInTheDocument();
    expect(screen.getByText(/very weak|weak/i)).toBeInTheDocument();
  });

  it('showsStrongLabel_forComplexPassword', () => {
    render(<PasswordStrengthMeter password="C0rrect-Horse-Battery-Staple-9!" />);
    expect(screen.getByText(/strong|good/i)).toBeInTheDocument();
  });
});