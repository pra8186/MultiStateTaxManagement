import '@testing-library/jest-dom';

// jsdom does not implement ResizeObserver, which Recharts uses inside
// ResponsiveContainer. Provide a no-op polyfill so chart components render in tests.
class ResizeObserverPolyfill implements ResizeObserver {
  observe(): void {}
  unobserve(): void {}
  disconnect(): void {}
}

if (typeof globalThis.ResizeObserver === 'undefined') {
  globalThis.ResizeObserver = ResizeObserverPolyfill as unknown as typeof ResizeObserver;
}
