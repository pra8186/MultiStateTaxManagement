import { useEffect, useState } from 'react';

import { useDebouncedGlobalLoading } from '@/hooks/useDebouncedGlobalLoading';
import { pickLoadingMessage } from '@/lib/loadingMessages';
import { FlyingButterfly } from './FlyingButterfly';

export function GlobalLoadingOverlay() {
  const visible = useDebouncedGlobalLoading();
  const [messageIndex, setMessageIndex] = useState(0);

  useEffect(() => {
    if (!visible) return undefined;
    setMessageIndex((i) => i + 1);
    const interval = setInterval(() => {
      setMessageIndex((i) => i + 1);
    }, 2400);
    return () => clearInterval(interval);
  }, [visible]);

  if (!visible) return null;

  const message = pickLoadingMessage(messageIndex);

  return (
    <div
      className="fixed inset-0 z-[200] flex items-center justify-center bg-navy/35 backdrop-blur-[2px]"
      role="status"
      aria-live="polite"
      aria-busy="true"
      aria-label={message}
    >
      <div className="mx-4 flex max-w-sm flex-col items-center rounded-xl border border-border bg-bg-card px-10 py-8 shadow-card-hover">
        <FlyingButterfly className="h-28 w-44" />
        <p className="mt-5 text-center text-base font-bold text-navy">{message}</p>
        <p className="mt-2 text-center text-xs text-text-muted">StateTrack is taking flight…</p>
      </div>
    </div>
  );
}
