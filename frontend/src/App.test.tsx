import { describe, it, expect } from 'vitest';
import { App } from './App';

// App composes a RouterProvider wired to a real BrowserRouter — exercising it
// inside jsdom triggers fetch+AbortSignal incompatibilities. Page-level tests
// (DashboardPage.test, SideNav.test, ComingSoonPage.test) cover the rendered
// output; this one just guards the module surface.
describe('App', () => {
  it('exports an App component', () => {
    expect(typeof App).toBe('function');
  });
});
