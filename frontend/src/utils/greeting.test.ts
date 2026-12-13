import { describe, expect, it } from 'vitest';
import { greeting } from './greeting';

const at = (hour: number) => new Date(2026, 11, 14, hour, 30);

describe('greeting', () => {
  it.each([
    [2, 'Bonne nuit'],
    [5, 'Bonjour'],
    [11, 'Bonjour'],
    [12, 'Bon après-midi'],
    [17, 'Bon après-midi'],
    [18, 'Bonsoir'],
    [23, 'Bonsoir'],
  ])('à %ih30 répond « %s »', (hour, expected) => {
    expect(greeting(at(hour))).toBe(expected);
  });
});
