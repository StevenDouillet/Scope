import { describe, expect, it } from 'vitest';
import { filterByTag, tagHue } from './tags';

describe('étiquettes', () => {
  it('donne une teinte stable, identique à l’application existante', () => {
    expect(tagHue('tt')).toBe(tagHue('tt'));
    // Valeur calculée par la fonction d'origine (charCodeAt) pour une clé ASCII.
    let h = 0;
    for (const ch of 'kdo') h = (h * 31 + ch.charCodeAt(0)) >>> 0;
    expect(tagHue('kdo')).toBe([262, 210, 32, 150, 330, 190, 0, 95][h % 8]);
  });

  it('filtre sur l’étiquette active', () => {
    const items = [
      { id: 'a', tags: [{ key: 'tt', label: 'TT' }] },
      { id: 'b', tags: [] },
    ];
    expect(filterByTag(items, 'tt').map((i) => i.id)).toEqual(['a']);
    expect(filterByTag(items, null)).toHaveLength(2);
  });
});
