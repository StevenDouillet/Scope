import { browser } from 'wxt/browser';

/**
 * Stockage lié au profil Chrome (chrome.storage.sync).
 * Limite de 8 Ko par élément → les listes sont découpées en morceaux :
 *   `<key>_n` = nombre de morceaux, `<key>_0`, `<key>_1`… = morceaux.
 */
export const CHUNK_MAX_BYTES = 7000;

const byteSize = (value: unknown): number => new TextEncoder().encode(JSON.stringify(value)).length;
const countKey = (key: string) => `${key}_n`;
const chunkKey = (key: string, i: number) => `${key}_${i}`;

export function chunkList<T>(items: readonly T[], maxBytes = CHUNK_MAX_BYTES): T[][] {
  const chunks: T[][] = [];
  let current: T[] = [];
  for (const item of items) {
    if (current.length && byteSize([...current, item]) > maxBytes) {
      chunks.push(current);
      current = [];
    }
    current.push(item);
  }
  if (current.length || !chunks.length) chunks.push(current);
  return chunks;
}

export const syncStorage = {
  async getObject<T extends object>(key: string): Promise<T | null> {
    const result = await browser.storage.sync.get(key);
    return (result[key] as T | undefined) ?? null;
  },

  async setObject<T extends object>(key: string, value: T): Promise<void> {
    await browser.storage.sync.set({ [key]: value });
  },

  async getList<T>(key: string): Promise<T[] | null> {
    const result = await browser.storage.sync.get(countKey(key));
    const count = result[countKey(key)] as number | undefined;
    if (count == null) return null;
    const keys = Array.from({ length: count }, (_, i) => chunkKey(key, i));
    const chunks = await browser.storage.sync.get(keys);
    return keys.flatMap((k) => (chunks[k] as T[] | undefined) ?? []);
  },

  async setList<T>(key: string, items: readonly T[]): Promise<void> {
    const chunks = chunkList(items);
    const previous = await browser.storage.sync.get(countKey(key));
    const previousCount = (previous[countKey(key)] as number | undefined) ?? 0;

    const payload: Record<string, unknown> = { [countKey(key)]: chunks.length };
    chunks.forEach((chunk, i) => (payload[chunkKey(key, i)] = chunk));
    await browser.storage.sync.set(payload);

    const stale = Array.from({ length: Math.max(0, previousCount - chunks.length) }, (_, i) =>
      chunkKey(key, chunks.length + i),
    );
    if (stale.length) await browser.storage.sync.remove(stale);
  },

  /** Appelle `listener` quand l'une des clés de base change (autre onglet / autre PC). */
  onChange(baseKeys: readonly string[], listener: (baseKey: string) => void): () => void {
    const handler = (changes: Record<string, unknown>, area: string) => {
      if (area !== 'sync') return;
      const changed = Object.keys(changes);
      for (const base of baseKeys) {
        if (changed.some((k) => k === base || k.startsWith(`${base}_`))) listener(base);
      }
    };
    browser.storage.onChanged.addListener(handler);
    return () => browser.storage.onChanged.removeListener(handler);
  },
};
