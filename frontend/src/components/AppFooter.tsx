export function AppFooter() {
  const year = new Date().getFullYear();

  return (
    <footer className="mt-auto border-t border-border bg-bg-header px-6 py-4">
      <div className="flex flex-col gap-2 text-xs text-text-muted sm:flex-row sm:items-center sm:justify-between">
        <p>
          <span className="font-bold text-navy">StateTrack</span>
          <span className="mx-2 text-border" aria-hidden>
            |
          </span>
          Multi-state tax residency &amp; filing insights
        </p>
        <p className="tabular-nums">© {year} StateTrack. All rights reserved.</p>
      </div>
    </footer>
  );
}
