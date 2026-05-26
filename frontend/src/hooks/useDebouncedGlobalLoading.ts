import { useEffect, useState } from 'react';
import { useIsFetching, useIsMutating } from '@tanstack/react-query';
import { useNavigation } from 'react-router-dom';

import { useManualGlobalLoading } from '@/lib/globalLoadingStore';

/**
 * Show the butterfly only if loading is still in progress after this delay.
 * Browsers schedule `setTimeout(0)` on the next task (~0ms); faster work never shows the overlay.
 */
export const LOADING_SHOW_DELAY_MS = 0;

/**
 * True only while navigation, fetch, or mutation work exceeds {@link LOADING_SHOW_DELAY_MS}.
 */
export function useDebouncedGlobalLoading(): boolean {
  const navigation = useNavigation();
  /** Initial loads only — not background refetches on cached data */
  const fetchCount = useIsFetching({
    predicate: (query) =>
      query.state.fetchStatus === 'fetching' && query.state.status === 'pending',
  });
  const mutateCount = useIsMutating();
  const manualBusy = useManualGlobalLoading();

  const rawBusy =
    navigation.state === 'loading' ||
    fetchCount > 0 ||
    mutateCount > 0 ||
    manualBusy;

  const [visible, setVisible] = useState(false);

  useEffect(() => {
    if (!rawBusy) {
      setVisible(false);
      return undefined;
    }

    const showTimer = setTimeout(() => setVisible(true), LOADING_SHOW_DELAY_MS);
    return () => clearTimeout(showTimer);
  }, [rawBusy]);

  return visible;
}
