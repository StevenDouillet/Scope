import { afterEach, describe, expect, it } from 'vitest';
import { en } from './messages/en';
import { fr } from './messages/fr';
import { intlLocale, labelled, locale, setLocale, t, tn } from './index';

/** Liste les clés d'un catalogue, à plat (`nav.tasks`…). */
function keysOf(node: object, prefix = ''): string[] {
  return Object.entries(node).flatMap(([key, value]) =>
    typeof value === 'string' ? [prefix + key] : keysOf(value as object, `${prefix}${key}.`),
  );
}

describe('traductions', () => {
  afterEach(() => {
    setLocale('fr');
  });

  it('traduit dans la langue courante et insère les paramètres', () => {
    expect(t('nav.tasks')).toBe('Tâches');
    expect(t('tasks.page.description', { count: 3 })).toContain('3 à traiter');

    setLocale('en');

    expect(t('nav.tasks')).toBe('Tasks');
    expect(t('tasks.page.description', { count: 3 })).toContain('3 to handle');
    expect(intlLocale()).toBe('en-US');
  });

  it('accorde au nombre selon les règles de chaque langue', () => {
    expect(tn('jobs.stats.offers', 0)).toBe('0 offre');
    expect(tn('jobs.stats.offers', 2)).toBe('2 offres');

    setLocale('en');

    expect(tn('jobs.stats.offers', 0)).toBe('0 offers');
    expect(tn('jobs.stats.offers', 1)).toBe('1 offer');
  });

  it('ignore une langue inconnue', () => {
    setLocale('de');

    expect(locale.value).toBe('fr');
  });

  it('relit le libellé d’une liste statique après un changement de langue', () => {
    const entry = labelled('TODO', 'tasks.status.todo');

    setLocale('en');

    expect(entry.label).toBe('To do');
  });

  it('traduit chaque texte français en anglais', () => {
    const english = keysOf(en);

    expect(english).toEqual(keysOf(fr));
    expect(english.filter((key) => !t(key as Parameters<typeof t>[0]))).toEqual([]);
  });
});
