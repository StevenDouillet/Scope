import { describe, expect, it } from 'vitest';
import { weatherCondition } from '../domain/weather-codes';
import { greeting, isoTime, isoWeek } from './date';
import { hostOf, looksLikeUrl, normalizeUrl, searchUrl } from './url';

describe('date', () => {
  it('calcule la semaine ISO', () => {
    expect(isoWeek(new Date(2026, 11, 6))).toBe(49);
    expect(isoWeek(new Date(2027, 0, 1))).toBe(53);
  });

  it('salue selon l’heure', () => {
    expect(greeting(new Date(2026, 0, 1, 3))).toBe('Bonne nuit');
    expect(greeting(new Date(2026, 0, 1, 9))).toBe('Bonjour');
    expect(greeting(new Date(2026, 0, 1, 15))).toBe('Bon après-midi');
    expect(greeting(new Date(2026, 0, 1, 20))).toBe('Bonsoir');
  });

  it('extrait l’heure ISO', () => {
    expect(isoTime('2026-12-06T08:06')).toBe('08:06');
    expect(isoTime(undefined)).toBe('--:--');
  });
});

describe('url', () => {
  it('reconnaît une URL', () => {
    expect(looksLikeUrl('github.com')).toBe(true);
    expect(looksLikeUrl('meteo lyon')).toBe(false);
  });

  it('normalise et extrait l’hôte', () => {
    expect(normalizeUrl('claude.ai')).toBe('https://claude.ai');
    expect(normalizeUrl('http://x.io')).toBe('http://x.io');
    expect(hostOf('https://www.youtube.com/watch')).toBe('youtube.com');
  });

  it('construit une recherche Google', () => {
    expect(searchUrl('météo lyon')).toBe('https://www.google.com/search?q=m%C3%A9t%C3%A9o%20lyon');
    expect(searchUrl('wxt.dev')).toBe('https://wxt.dev');
  });
});

describe('weatherCondition', () => {
  it('traduit les codes WMO', () => {
    expect(weatherCondition(0, true)).toEqual({ label: 'Ensoleillé', icon: 'sun' });
    expect(weatherCondition(0, false).icon).toBe('moon');
    expect(weatherCondition(63).label).toBe('Pluie');
    expect(weatherCondition(95).icon).toBe('storm');
  });
});
