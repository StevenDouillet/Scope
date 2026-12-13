import type { Settings } from '../models';
import { SYNC_KEYS } from '../services/storage-keys';
import { syncStorage } from '../services/sync-storage.service';

export const DEFAULT_BASE_NAME = 'homebase';
export const DEFAULT_FIRST_NAME = 'Steven';

class SettingsStore {
  value = $state<Settings>({ baseName: DEFAULT_BASE_NAME, firstName: DEFAULT_FIRST_NAME });
  readonly baseName = $derived(this.value.baseName || DEFAULT_BASE_NAME);
  readonly firstName = $derived(this.value.firstName || DEFAULT_FIRST_NAME);

  async load(): Promise<void> {
    const stored = await syncStorage.getObject<Partial<Settings>>(SYNC_KEYS.settings);
    this.value = {
      baseName: stored?.baseName || DEFAULT_BASE_NAME,
      firstName: stored?.firstName || DEFAULT_FIRST_NAME,
    };
  }

  async update(patch: Partial<Settings>): Promise<void> {
    this.value = { ...this.value, ...patch };
    await syncStorage.setObject(SYNC_KEYS.settings, $state.snapshot(this.value));
  }
}

export const settingsStore = new SettingsStore();
