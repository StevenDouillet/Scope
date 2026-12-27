import { describe, expect, it } from 'vitest';
import { containIn } from './logoImage';

describe('cadrage du logo', () => {
  it('centre une image large ou haute sans la déformer', () => {
    expect(containIn(128, 256, 128)).toEqual({ x: 0, y: 32, width: 128, height: 64 });
    expect(containIn(128, 32, 64)).toEqual({ x: 32, y: 0, width: 64, height: 128 });
  });

  it('remplit le carré quand l’image n’annonce pas de dimensions', () => {
    expect(containIn(128, 0, 0)).toEqual({ x: 0, y: 0, width: 128, height: 128 });
  });
});
