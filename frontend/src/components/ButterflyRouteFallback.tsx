import { FlyingButterfly } from './FlyingButterfly';
import { pickLoadingMessage } from '@/lib/loadingMessages';

interface ButterflyRouteFallbackProps {
  seed?: number;
}

export function ButterflyRouteFallback({ seed = 0 }: ButterflyRouteFallbackProps) {
  return (
    <div
      className="flex min-h-[50vh] flex-col items-center justify-center gap-4 p-8"
      role="status"
      aria-live="polite"
      aria-busy="true"
    >
      <FlyingButterfly className="h-24 w-40" />
      <p className="max-w-xs text-center text-sm font-semibold text-navy">{pickLoadingMessage(seed)}</p>
    </div>
  );
}
