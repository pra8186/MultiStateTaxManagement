export function WorkLogLanding() {
  return (
    <div className="flex min-h-[60vh] items-center justify-center p-6">
      <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
        <h1 className="text-xl font-semibold text-text-primary">Open work log entry</h1>
        <p className="mt-2 text-sm text-text-secondary">
          Until sign-in is available, navigate directly to{' '}
          <code className="text-accent-light">/work-day-entry/&lt;your-user-id&gt;</code>.
        </p>
      </div>
    </div>
  );
}
