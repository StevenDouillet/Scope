export class HttpError extends Error {
  constructor(
    readonly status: number,
    readonly url: string,
  ) {
    super(`HTTP ${status} — ${url}`);
    this.name = 'HttpError';
  }
}

export interface RequestOptions {
  timeoutMs?: number;
  signal?: AbortSignal;
}

/** GET JSON typé avec délai d'expiration. */
export async function getJson<T>(
  url: string | URL,
  { timeoutMs = 8000, signal }: RequestOptions = {},
): Promise<T> {
  const timeout = AbortSignal.timeout(timeoutMs);
  const res = await fetch(url, { signal: signal ? AbortSignal.any([signal, timeout]) : timeout });
  if (!res.ok) throw new HttpError(res.status, String(url));
  return (await res.json()) as T;
}
