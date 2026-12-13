import { describe, expect, it } from 'vitest';
import { SAMPLE_TEXTS } from './__fixtures__';
import { buildTagIndex, tagHue } from './tags';

describe('tags', () => {
  // Les sous-tâches (« --> ») ne sont pas étiquetées : on ne garde que les éléments.
  const idx = buildTagIndex(SAMPLE_TEXTS.filter((t) => !/^Revoir|^Système|^Synchro|^Visu/.test(t)));

  it('déduit les préfixes partagés, sans les verbes', () => {
    expect([...idx.labels.values()].sort()).toEqual(['Jeux', 'Kdo', 'Plugin', 'Site', 'TT']);
  });

  it('reconnaît une étiquette connue ailleurs dans le texte', () => {
    expect(idx.of('Montage pneu audi tt')).toEqual(['tt']);
    expect(idx.of('Check kdo pas recu')).toEqual(['kdo']);
    expect(idx.of('Prendre un VPS')).toEqual([]);
  });

  it('accepte les #étiquettes explicites', () => {
    expect(idx.of('Acheter du pain #courses')).toEqual(['courses']);
    expect(idx.labels.get('courses')).toBe('courses');
  });

  it('donne une couleur stable', () => {
    expect(tagHue('tt')).toBe(tagHue('tt'));
  });
});
