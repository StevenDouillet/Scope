import { existsSync, readFileSync } from 'node:fs';
import { extname, join, resolve } from 'node:path';
import type { Page } from '@playwright/test';

/** Build de l'ancienne extension Homebase (produit par `npm run build` dans legacy/). */
export const LEGACY_EXTENSION_DIR = resolve(
  import.meta.dirname,
  '../../../legacy/homebase-svelte/.output/chrome-mv3',
);

/** Origine fictive (sécurisée : `crypto.randomUUID` l'exige) qui sert les fichiers de l'extension. */
export const LEGACY_ORIGIN = 'https://homebase.test';

export const legacyExtensionAvailable = (): boolean =>
  existsSync(join(LEGACY_EXTENSION_DIR, 'newtab.html'));

const CONTENT_TYPES: Record<string, string> = {
  '.html': 'text/html',
  '.js': 'text/javascript',
  '.css': 'text/css',
  '.png': 'image/png',
  '.svg': 'image/svg+xml',
  '.json': 'application/json',
};

/**
 * Ouvre l'ancienne extension comme une page web : ses fichiers sont servis
 * depuis le disque et l'API `chrome.storage` est remplacée par un stockage en
 * mémoire prérempli avec `syncData` (et `localData` pour `chrome.storage.local`). Le navigateur headless de Playwright ne
 * charge pas les extensions ; seul le rendu nous intéresse ici.
 */
export async function openLegacy(
  page: Page,
  syncData: Record<string, unknown>,
  hash: string,
  localData: Record<string, unknown> = {},
): Promise<void> {
  await page.addInitScript(
    ([initialSync, initialLocal]) => {
      const sync = new Map<string, unknown>(Object.entries(initialSync));
      const local = new Map<string, unknown>(Object.entries(initialLocal));
      const area = (store: Map<string, unknown>) => ({
        get(keys: string | string[] | null) {
          const list = keys === null ? [...store.keys()] : Array.isArray(keys) ? keys : [keys];
          const result: Record<string, unknown> = {};
          for (const key of list) if (store.has(key)) result[key] = store.get(key);
          return Promise.resolve(result);
        },
        set(items: Record<string, unknown>) {
          for (const [key, value] of Object.entries(items)) store.set(key, value);
          return Promise.resolve();
        },
        remove(keys: string | string[]) {
          for (const key of Array.isArray(keys) ? keys : [keys]) store.delete(key);
          return Promise.resolve();
        },
      });
      (globalThis as unknown as { chrome: unknown }).chrome = {
        runtime: { id: 'homebase-visual-test' },
        storage: {
          sync: area(sync),
          local: area(local),
          onChanged: { addListener: () => undefined, removeListener: () => undefined },
        },
      };
    },
    [syncData, localData] as const,
  );

  await page.route(`${LEGACY_ORIGIN}/**`, (route) => {
    const path = new URL(route.request().url()).pathname.replace(/^\//, '') || 'newtab.html';
    const file = join(LEGACY_EXTENSION_DIR, path);
    if (!file.startsWith(LEGACY_EXTENSION_DIR) || !existsSync(file))
      return route.fulfill({ status: 404 });
    return route.fulfill({
      body: readFileSync(file),
      contentType: CONTENT_TYPES[extname(file)] ?? 'application/octet-stream',
    });
  });
  // Aucun appel réseau externe (météo, géolocalisation par IP…).
  await page.route(/^https?:\/\/(?!homebase\.test|localhost)/, (route) => route.abort());

  await page.goto(`${LEGACY_ORIGIN}/newtab.html${hash}`);
}
