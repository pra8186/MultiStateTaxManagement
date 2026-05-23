import { useEffect, useState } from 'react';

import { LOADING_SHOW_DELAY_MS } from '@/hooks/useDebouncedGlobalLoading';
import { ButterflyRouteFallback } from './ButterflyRouteFallback';

interface DebouncedButterflyFallbackProps {
  seed?: number;
}

/**
 * Suspense fallback: butterfly only if the lazy chunk is still loading after {@link LOADING_SHOW_DELAY_MS}.
 */
export function DebouncedButterflyFallback({ seed = 0 }: DebouncedButterflyFallbackProps) {
  const [show, setShow] = useState(false);

  useEffect(() => {
    let cancelled = false;
    const timer = setTimeout(() => {
      if (!cancelled) setShow(true);
    }, LOADING_SHOW_DELAY_MS);
    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, []);

  if (!show) return null;

  return <ButterflyRouteFallback seed={seed} />;
}
