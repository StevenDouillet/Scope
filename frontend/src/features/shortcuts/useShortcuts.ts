import { ref } from 'vue';
import { useServerSync } from '@/features/workitems/useServerSync';
import { shortcutsApi, type Shortcut } from '@/services/api/shortcutsApi';
import { useToastStore } from '@/stores/toast';
import { moveShortcut } from './shortcuts';

/**
 * Raccourcis de la page et actions associées. Comme les autres pages, l'écran
 * est mis à jour tout de suite puis l'état du serveur est rechargé.
 */
export function useShortcuts() {
  const toast = useToastStore();
  const shortcuts = ref<Shortcut[]>([]);
  const loaded = ref(false);
  const loadError = ref(false);

  async function reload(): Promise<void> {
    shortcuts.value = await shortcutsApi.list();
  }

  const { persist } = useServerSync(reload);

  async function load(): Promise<void> {
    try {
      await reload();
      loadError.value = false;
    } catch {
      loadError.value = true;
    } finally {
      loaded.value = true;
    }
  }

  /** Ajoute un raccourci et confirme par un message, comme l'existant. */
  async function add(name: string, url: string): Promise<boolean> {
    const trimmedName = name.trim();
    if (!trimmedName || !url.trim()) return false;
    const saved = await persist(() => shortcutsApi.create(trimmedName, url.trim()));
    if (saved) toast.notify(`Raccourci « ${trimmedName} » ajouté`);
    return saved;
  }

  async function remove(id: string): Promise<void> {
    shortcuts.value = shortcuts.value.filter((shortcut) => shortcut.id !== id);
    await persist(() => shortcutsApi.remove(id));
  }

  /** Glisser-déposer : `fromId` prend la place de `toId`. */
  async function move(fromId: string, toId: string): Promise<void> {
    const next = moveShortcut(shortcuts.value, fromId, toId);
    if (next.every((shortcut, index) => shortcut.id === shortcuts.value[index]?.id)) return;
    shortcuts.value = next;
    await persist(() => shortcutsApi.reorder(next.map((shortcut) => shortcut.id)));
  }

  return { shortcuts, loaded, loadError, load, add, remove, move };
}
