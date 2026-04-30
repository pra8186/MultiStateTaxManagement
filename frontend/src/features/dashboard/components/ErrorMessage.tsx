interface ErrorMessageProps {
  title?: string;
  message: string;
  onRetry?: () => void;
}

export function ErrorMessage({
  title = 'Failed to load dashboard',
  message,
  onRetry,
}: ErrorMessageProps) {
  return (
    <div
      role="alert"
      className="flex flex-col items-start gap-3 rounded border border-red/40 bg-red/10 p-5 text-text-primary"
    >
      <div>
        <h3 className="text-sm font-semibold text-red">{title}</h3>
        <p className="mt-1 text-sm text-text-secondary">{message}</p>
      </div>
      {onRetry ? (
        <button
          type="button"
          onClick={onRetry}
          className="rounded border border-border bg-bg-card px-3 py-1.5 text-sm font-medium text-text-primary hover:bg-bg-card-hover focus:outline-none focus:ring-2 focus:ring-accent"
        >
          Retry
        </button>
      ) : null}
    </div>
  );
}
