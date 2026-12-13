import { describe, expect, it } from 'vitest';
import type { Shortcut } from '../models';
import { moveShortcut, toShortcut } from './shortcuts';

const s = (id: string): Shortcut => ({ id, name: id, url: `https://${id}.com` });

describe('shortcuts', () => {
  const list = [s('a'), s('b'), s('c'), s('d')];

  it('déplace un raccourci à la place d’un autre', () => {
    expect(moveShortcut(list, 'd', 'a').map((x) => x.id)).toEqual(['d', 'a', 'b', 'c']);
    expect(moveShortcut(list, 'a', 'c').map((x) => x.id)).toEqual(['b', 'c', 'a', 'd']);
    expect(moveShortcut(list, 'zz', 'a')).toEqual(list);
  });

  it('retire le groupe des anciennes données', () => {
    const legacy = { ...s('a'), group: 'Perso' } as Shortcut;
    expect(toShortcut(legacy)).toEqual(s('a'));
  });
});
