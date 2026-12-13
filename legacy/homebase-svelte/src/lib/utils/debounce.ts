export interface Debounced {
  (): void;
  readonly pending: boolean;
  flush(): void;
}

/** Retarde l'appel de `fn` ; `pending` indique qu'une exécution est en attente. */
export function debounce(fn: () => void, delayMs: number): Debounced {
  let timer: ReturnType<typeof setTimeout> | undefined;
  const run = () => {
    timer = undefined;
    fn();
  };
  const debounced = (() => {
    clearTimeout(timer);
    timer = setTimeout(run, delayMs);
  }) as Debounced;
  Object.defineProperty(debounced, 'pending', { get: () => timer !== undefined });
  debounced.flush = () => {
    if (timer === undefined) return;
    clearTimeout(timer);
    run();
  };
  return debounced;
}
