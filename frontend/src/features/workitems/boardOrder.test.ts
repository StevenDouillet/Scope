import { describe, expect, it } from 'vitest';
import { placeInColumn } from './boardOrder';

const card = (id: string, status = 'TODO') => ({ id, status, position: 0 });

describe('ordre des cartes', () => {
  it('insère la carte avant une autre et renumérote seulement sa colonne', () => {
    const [a, b, c, other] = [card('a'), card('b'), card('c'), card('x', 'DONE')];

    expect(placeInColumn([a, b, c, other], c, 'b')).toEqual(['a', 'c', 'b']);
    expect([a, c, b].map((item) => item.position)).toEqual([1, 2, 3]);
    expect(other.position).toBe(0);
  });

  it('place la carte en fin de colonne sans repère', () => {
    const [a, b] = [card('a'), card('b')];

    expect(placeInColumn([a, b], a, null)).toEqual(['b', 'a']);
  });
});
