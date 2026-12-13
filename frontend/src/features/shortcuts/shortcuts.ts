import type { Shortcut } from '@/services/api/shortcutsApi';

/** Longueur maximale d'un nom saisi (comme l'application existante). */
export const SHORTCUT_NAME_MAX_LENGTH = 30;

/** Déplace le raccourci `fromId` à la position qu'occupe `toId`. */
export function moveShortcut(
  shortcuts: readonly Shortcut[],
  fromId: string,
  toId: string,
): Shortcut[] {
  const list = [...shortcuts];
  const from = list.findIndex((shortcut) => shortcut.id === fromId);
  const to = list.findIndex((shortcut) => shortcut.id === toId);
  if (from < 0 || to < 0 || from === to) return list;
  const [item] = list.splice(from, 1);
  if (item) list.splice(to, 0, item);
  return list;
}

/** Initiales affichées quand l'icône du site ne charge pas (« Google Drive » → « GD »). */
export function initialsOf(name: string): string {
  return (
    name
      .split(/\s+/)
      .map((word) => word[0] ?? '')
      .slice(0, 2)
      .join('')
      .toUpperCase() || '?'
  );
}
