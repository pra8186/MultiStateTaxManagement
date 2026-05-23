export const LOADING_MESSAGES: readonly string[] = [
  'A butterfly is carrying your tax data…',
  'Fluttering through state lines and filings…',
  'Spreading wings over your dashboard…',
  'Almost there—light as a butterfly landing…',
  'Gathering insights on the breeze…',
  'Your numbers are taking flight…',
  'Catching the wind toward fresh results…',
  'StateTrack is loading with a gentle flutter…',
];

export function pickLoadingMessage(seed: number): string {
  return LOADING_MESSAGES[Math.abs(seed) % LOADING_MESSAGES.length];
}
