// Shown when the user navigates to /dashboard without a profile id.
// Until auth is wired up, profile id lives in the URL, so we direct the user
// to open the parameterized URL.
export function DashboardLanding() {
  return (
    <div className="flex min-h-[60vh] items-center justify-center p-6">
      <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
        <h1 className="text-xl font-semibold text-text-primary">Open your dashboard</h1>
        <p className="mt-2 text-sm text-text-secondary">
          Until sign-in is available, navigate directly to{' '}
          <code className="text-accent-light">/dashboard/&lt;your-profile-id&gt;</code>.
        </p>
      </div>
    </div>
  );
}
