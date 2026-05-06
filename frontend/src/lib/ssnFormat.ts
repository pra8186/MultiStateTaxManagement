/**
 * Strips all non-digit characters from an SSN input.
 * "123-45-6789" -> "123456789"
 */
export function stripSsn(value: string): string {
  return value.replace(/\D/g, '');
}

/**
 * Formats a digits-only string as XXX-XX-XXXX as the user types.
 * Truncates to 9 digits max.
 * "12345" -> "123-45"
 * "123456789" -> "123-45-6789"
 * "1234567890" -> "123-45-6789" (extra digit dropped)
 */
export function formatSsnDisplay(rawValue: string): string {
  const digits = stripSsn(rawValue).slice(0, 9);
  if (digits.length <= 3) return digits;
  if (digits.length <= 5) return `${digits.slice(0, 3)}-${digits.slice(3)}`;
  return `${digits.slice(0, 3)}-${digits.slice(3, 5)}-${digits.slice(5)}`;
}