import { createBrowserRouter } from 'react-router-dom';

/**
 * Central route definitions.
 *
 * Story owners: add your routes to the `children` array below, keeping them
 * grouped by feature (auth routes together, dashboard routes together, etc.)
 * and using lazy imports for page components.
 */
export const router = createBrowserRouter([
  {
    path: '/',
    element: (
      <div className="flex min-h-screen items-center justify-center bg-bg-body text-text-primary">
        <div className="text-center">
          <h1 className="text-2xl font-bold">StateTrack</h1>
          <p className="mt-2 text-sm text-text-secondary">
            Scaffold is live. Story owners: add your routes in{' '}
            <code className="text-accent-light">src/routes.tsx</code>.
          </p>
        </div>
      </div>
    ),
  },
]);
