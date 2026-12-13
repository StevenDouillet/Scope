import { defaultShortcuts, moveShortcut, toShortcut } from '../domain/shortcuts';
import type { Shortcut } from '../models';
import { SYNC_KEYS } from '../services/storage-keys';
import { syncStorage } from '../services/sync-storage.service';
import { debounce } from '../utils/debounce';
import { uid } from '../utils/id';
import { normalizeUrl } from '../utils/url';

class ShortcutsStore {
  items = $state<Shortcut[]>([]);
  editMode = $state(false);
  formOpen = $state(false);

  readonly save = debounce(() => {
    syncStorage
      .setList(SYNC_KEYS.shortcuts, $state.snapshot(this.items))
      .catch((e) => console.warn('[shortcuts] sync', e));
  }, 400);

  async load(): Promise<void> {
    const stored = await syncStorage.getList<Shortcut>(SYNC_KEYS.shortcuts);
    if (stored) {
      this.items = stored.map(toShortcut);
    } else {
      this.items = defaultShortcuts();
      this.save();
    }
  }

  async refresh(): Promise<void> {
    if (this.save.pending) return;
    const stored = await syncStorage.getList<Shortcut>(SYNC_KEYS.shortcuts);
    if (stored) this.items = stored.map(toShortcut);
  }

  add(input: { name: string; url: string }): void {
    this.items.push({ id: uid(), name: input.name.trim(), url: normalizeUrl(input.url) });
    this.save();
  }

  remove(id: string): void {
    this.items = this.items.filter((s) => s.id !== id);
    this.save();
  }

  move(fromId: string, toId: string): void {
    this.items = moveShortcut(this.items, fromId, toId);
    this.save();
  }
}

export const shortcutsStore = new ShortcutsStore();
