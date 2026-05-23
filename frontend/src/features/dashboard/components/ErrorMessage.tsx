import { AlertTriangle } from 'lucide-react';

interface ErrorMessageProps {
  title?: string;
  message: string;
  onRetry?: () => void;
}

function InlineButterflyAccent() {
  return (
    <svg viewBox="0 0 200 120" className="butterfly-flyer h-10 w-12 shrink-0 opacity-90" aria-hidden>
      <g className="butterfly-flight">
        <g className="butterfly-body" transform="translate(88, 52)">
          <ellipse cx="12" cy="14" rx="4" ry="12" fill="#00205b" />
          <path
            className="butterfly-wing butterfly-wing-left"
            d="M12 10 C-8 0 -28 8 -22 28 C-10 32 4 24 12 18 Z"
            fill="#d0271d"
            opacity="0.85"
          />
          <path
            className="butterfly-wing butterfly-wing-right"
            d="M12 10 C32 0 52 8 46 28 C34 32 20 24 12 18 Z"
            fill="#2563eb"
            opacity="0.8"
          />
        </g>
      </g>
    </svg>
  );
}

export function ErrorMessage({
  title = 'Failed to load dashboard',
  message,
  onRetry,
}: ErrorMessageProps) {
  return (
    <div
      role="alert"
      className="inline-alert-panel inline-alert-panel-error animate-fade-in"
    >
      <div className="relative flex flex-col items-start gap-4 sm:flex-row sm:items-center">
        <div className="flex gap-3">
          <span className="app-toast-icon app-toast-icon-error" aria-hidden>
            <AlertTriangle className="h-6 w-6" strokeWidth={2.25} />
          </span>
          <div>
            <div className="flex items-center gap-2">
              <h3 className="text-base font-bold">{title}</h3>
              <InlineButterflyAccent />
            </div>
            <p className="mt-2 text-sm font-medium leading-relaxed">{message}</p>
          </div>
        </div>
        {onRetry ? (
          <button type="button" onClick={onRetry} className="btn-primary shrink-0 shadow-md">
            Retry
          </button>
        ) : null}
      </div>
    </div>
  );
}
