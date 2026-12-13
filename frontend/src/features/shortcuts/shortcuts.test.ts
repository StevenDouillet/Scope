import { describe, expect, it } from 'vitest';
import { pad2 } from '@/utils/date';
import { initialsOf, moveShortcut } from './shortcuts';

const list = [
  { id: 'a', name: 'Gmail', url: 'https://mail.google.com' },
  { id: 'b', name: 'Agenda', url: 'https://calendar.google.com' },
  { id: 'c', name: 'Drive', url: 'https://drive.google.com' },
];

describe('raccourcis', () => {
  it('déplace un raccourci à la place d’un autre', () => {
    expect(moveShortcut(list, 'c', 'a').map((s) => s.id)).toEqual(['c', 'a', 'b']);
    expect(moveShortcut(list, 'a', 'c').map((s) => s.id)).toEqual(['b', 'c', 'a']);
  });

  it('ne change rien pour un identifiant inconnu ou identique', () => {
    expect(moveShortcut(list, 'x', 'a').map((s) => s.id)).toEqual(['a', 'b', 'c']);
    expect(moveShortcut(list, 'a', 'a').map((s) => s.id)).toEqual(['a', 'b', 'c']);
  });

  it('calcule les initiales et le numéro sur deux chiffres', () => {
    expect(initialsOf('Google Drive Pro')).toBe('GD');
    expect(initialsOf('   ')).toBe('?');
    expect(pad2(3)).toBe('03');
  });
});
