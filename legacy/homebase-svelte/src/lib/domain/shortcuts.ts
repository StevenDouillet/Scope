import type { Shortcut } from '../models';
import { uid } from '../utils/id';

/** Déplace l'élément `fromId` à la position qu'occupe `toId`. */
export function moveShortcut(
  shortcuts: readonly Shortcut[],
  fromId: string,
  toId: string,
): Shortcut[] {
  const list = [...shortcuts];
  const from = list.findIndex((s) => s.id === fromId);
  const to = list.findIndex((s) => s.id === toId);
  if (from < 0 || to < 0 || from === to) return list;
  const [item] = list.splice(from, 1);
  if (item) list.splice(to, 0, item);
  return list;
}

/** Ne garde que les champs connus (les anciennes versions stockaient un groupe). */
export const toShortcut = ({ id, name, url }: Shortcut): Shortcut => ({ id, name, url });

const make = (name: string, url: string): Shortcut => ({ id: uid(), name, url });

export const defaultShortcuts = (): Shortcut[] => [
  make('Gmail', 'https://mail.google.com'),
  make('Agenda', 'https://calendar.google.com'),
  make('Drive', 'https://drive.google.com'),
  make('Claude', 'https://claude.ai'),
  make('GitHub', 'https://github.com'),
  make('YouTube', 'https://youtube.com'),
  make('Netflix', 'https://netflix.com'),
  make('Maps', 'https://maps.google.com'),
];
