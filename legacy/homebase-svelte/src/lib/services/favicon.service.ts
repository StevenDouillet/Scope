import { browser } from 'wxt/browser';

/** Favicon via l'API interne de Chrome (permission "favicon"), sans requête externe. */
export function faviconUrl(pageUrl: string, size = 32): string {
  const url = new URL(`chrome-extension://${browser.runtime.id}/_favicon/`);
  url.searchParams.set('pageUrl', pageUrl);
  url.searchParams.set('size', String(size));
  return url.toString();
}
