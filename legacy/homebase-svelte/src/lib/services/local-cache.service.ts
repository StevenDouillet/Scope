import { browser } from 'wxt/browser';

/** Cache propre à cette machine (non synchronisé). */
export const localCache = {
  async get<T>(key: string): Promise<T | null> {
    const result = await browser.storage.local.get(key);
    return (result[key] as T | undefined) ?? null;
  },

  async set<T>(key: string, value: T): Promise<void> {
    await browser.storage.local.set({ [key]: value });
  },

  async remove(key: string): Promise<void> {
    await browser.storage.local.remove(key);
  },
};
