import { describe, expect, it } from 'vitest';
import { splitLinks } from './links';

describe('liens dans un texte', () => {
  it('isole les adresses web, sans la ponctuation finale', () => {
    expect(splitLinks('Visio : https://meet.example.com/abc?x=1. À lundi')).toEqual([
      { text: 'Visio : ', link: false },
      { text: 'https://meet.example.com/abc?x=1', link: true },
      { text: '. À lundi', link: false },
    ]);
  });

  it('ne rend jamais cliquable un autre schéma', () => {
    expect(splitLinks('javascript:alert(1)')).toEqual([
      { text: 'javascript:alert(1)', link: false },
    ]);
  });
});
