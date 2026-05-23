import { AlertCircle } from 'lucide-react';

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
      className="flex flex-col items-start gap-4 rounded-lg border border-red/25 bg-red/[0.06] p-5 sm:flex-row sm:items-center"
    >
      <div className="flex gap-3">
        <AlertCircle className="h-5 w-5 shrink-0 text-accent" aria-hidden />
        <div>
          <h3 className="text-sm font-bold text-accent">{title}</h3>
          <p className="mt-1 text-sm text-text-secondary">{message}</p>
        </div>
      </div>
      {onRetry ? (
        <button type="button" onClick={onRetry} className="btn-primary shrink-0">
          Retry
        </button>
      ) : null}
    </div>
  );
}
