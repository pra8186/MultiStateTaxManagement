import type { ReactNode } from 'react';
import toast from 'react-hot-toast';
import { AlertTriangle, Info } from 'lucide-react';

import {
  BACKEND_SERVER_TIMEOUT_MESSAGE,
  getUserFacingApiErrorMessage,
  isBackendUnavailableError,
} from '@/api/client';

const BACKEND_TOAST_ID = 'backend-server-timeout';

const toastBaseClass =
  'app-toast pointer-events-auto flex w-full max-w-md items-start gap-3 rounded-xl border px-4 py-3.5 shadow-lg backdrop-blur-sm transition-all duration-300';

function ToastButterflyMark({ className = 'h-9 w-11 shrink-0' }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 200 120"
      className={`butterfly-flyer ${className}`}
      aria-hidden
    >
      <g className="butterfly-flight">
        <g className="butterfly-body" transform="translate(88, 52)">
          <ellipse cx="12" cy="14" rx="4" ry="12" fill="#00205b" />
          <circle cx="12" cy="4" r="4" fill="#00205b" />
          <path
            className="butterfly-wing butterfly-wing-left"
            d="M12 10 C-8 0 -28 8 -22 28 C-10 32 4 24 12 18 Z"
            fill="#d0271d"
            opacity="0.9"
          />
          <path
            className="butterfly-wing butterfly-wing-right"
            d="M12 10 C32 0 52 8 46 28 C34 32 20 24 12 18 Z"
            fill="#2563eb"
            opacity="0.85"
          />
        </g>
      </g>
    </svg>
  );
}

function ToastFrame({
  visible,
  tone,
  title,
  message,
  icon,
  toastId,
}: {
  visible: boolean;
  tone: 'error' | 'success' | 'info';
  title: string;
  message: string;
  icon: ReactNode;
  toastId: string;
}) {
  const toneClass =
    tone === 'success'
      ? 'app-toast-success border-emerald-400/50 bg-emerald-50/95 text-emerald-950'
      : tone === 'error'
        ? 'app-toast-error border-accent/40 bg-white'
        : 'app-toast-info border-navy/30 bg-sky-50/95 text-navy';

  return (
    <MotionToastWrapper visible={visible} className={`${toastBaseClass} ${toneClass}`}>
      {icon}
      <div className="min-w-0 flex-1 pt-0.5">
        <p className="text-sm font-bold leading-snug">{title}</p>
        <p className="mt-1 text-sm font-medium leading-snug opacity-95">{message}</p>
      </div>
      <button
        type="button"
        className="app-toast-dismiss shrink-0 rounded-md px-2 py-1 text-xs font-semibold uppercase tracking-wide opacity-70 transition hover:opacity-100 focus:outline-none focus:ring-2 focus:ring-navy/20"
        onClick={() => toast.dismiss(toastId)}
      >
        Dismiss
      </button>
    </MotionToastWrapper>
  );
}

function MotionToastWrapper({
  visible,
  className,
  children,
}: {
  visible: boolean;
  className?: string;
  children: ReactNode;
}) {
  return (
    <div
      className={`${className ?? ''} ${
        visible ? 'animate-toast-in opacity-100' : 'animate-toast-out opacity-0'
      }`}
    >
      {children}
    </div>
  );
}

function showStyledToast(
  tone: 'error' | 'success' | 'info',
  title: string,
  message: string,
  icon: ReactNode,
  options?: { id?: string; duration?: number },
) {
  return toast.custom(
    (t) => (
      <ToastFrame
        visible={t.visible}
        tone={tone}
        title={title}
        message={message}
        icon={icon}
        toastId={t.id}
      />
    ),
    {
      id: options?.id,
      duration: options?.duration ?? (tone === 'error' ? 7000 : 5000),
    },
  );
}

export function showBackendTimeoutToast() {
  return showStyledToast(
    'error',
    'Connection issue',
    BACKEND_SERVER_TIMEOUT_MESSAGE,
    (
      <span className="app-toast-icon app-toast-icon-error" aria-hidden>
        <AlertTriangle className="h-6 w-6" strokeWidth={2.25} />
      </span>
    ),
    { id: BACKEND_TOAST_ID, duration: 8000 },
  );
}

export function showErrorToast(message: string) {
  const isBackend = message === BACKEND_SERVER_TIMEOUT_MESSAGE;
  return showStyledToast(
    'error',
    isBackend ? 'Connection issue' : 'Something went wrong',
    message,
    (
      <span className="app-toast-icon app-toast-icon-error" aria-hidden>
        <AlertTriangle className="h-6 w-6" strokeWidth={2.25} />
      </span>
    ),
    isBackend ? { id: BACKEND_TOAST_ID, duration: 8000 } : undefined,
  );
}

export function showSuccessToast(message: string) {
  return showStyledToast('success', 'All set!', message, <ToastButterflyMark />);
}

export function showInfoToast(message: string) {
  return showStyledToast(
    'info',
    'Heads up',
    message,
    (
      <span className="app-toast-icon app-toast-icon-info" aria-hidden>
        <Info className="h-6 w-6" strokeWidth={2.25} />
      </span>
    ),
  );
}

/** Shows a styled error toast unless the backend-unavailable toast was already raised globally. */
export function showApiErrorToast(error: unknown, fallback?: string) {
  if (isBackendUnavailableError(error)) {
    return;
  }
  showErrorToast(getUserFacingApiErrorMessage(error, fallback));
}
