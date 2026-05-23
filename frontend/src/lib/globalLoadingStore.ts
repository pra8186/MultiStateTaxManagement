import { useSyncExternalStore } from 'react';

let pendingCount = 0;
const listeners = new Set<() => void>();

function emit() {
  listeners.forEach((listener) => listener());
}

export function beginGlobalLoading(): void {
  pendingCount += 1;
  emit();
}

export function endGlobalLoading(): void {
  pendingCount = Math.max(0, pendingCount - 1);
  emit();
}

function subscribe(listener: () => void): () => void {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

function getSnapshot(): boolean {
  return pendingCount > 0;
}

/** True while auth forms or other callers hold an explicit global loading signal. */
export function useManualGlobalLoading(): boolean {
  return useSyncExternalStore(subscribe, getSnapshot, getSnapshot);
}
