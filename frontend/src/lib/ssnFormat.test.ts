import { describe, it, expect } from 'vitest';

import { stripSsn, formatSsnDisplay } from './ssnFormat';

describe('ssnFormat', () => {
  it('stripSsn_removesAllNonDigits', () => {
    expect(stripSsn('123-45-6789')).toBe('123456789');
    expect(stripSsn(' 12 ab 34 ')).toBe('1234');
    expect(stripSsn('')).toBe('');
  });

  it('formatSsnDisplay_formatsAs9DigitsWithDashes', () => {
    expect(formatSsnDisplay('123')).toBe('123');
    expect(formatSsnDisplay('12345')).toBe('123-45');
    expect(formatSsnDisplay('123456789')).toBe('123-45-6789');
  });

  it('formatSsnDisplay_truncatesBeyond9Digits', () => {
    expect(formatSsnDisplay('1234567890')).toBe('123-45-6789');
    expect(formatSsnDisplay('123-45-67890123')).toBe('123-45-6789');
  });
});