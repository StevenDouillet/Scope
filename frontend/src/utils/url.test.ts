import { describe, expect, it } from 'vitest';
import { hostOf, normalizeUrl, searchUrl } from './url';

describe('adresses web', () => {
  it('complète le schéma manquant', () => {
    expect(normalizeUrl(' acme.fr/jobs ')).toBe('https://acme.fr/jobs');
    expect(normalizeUrl('http://acme.fr')).toBe('http://acme.fr');
  });

  it('extrait le nom d’hôte sans www', () => {
    expect(hostOf('https://www.welcometothejungle.com/fr/jobs/1')).toBe('welcometothejungle.com');
    expect(hostOf('pas une url')).toBe('pas une url');
  });
});

describe('recherche', () => {
  it('ouvre directement une adresse, sinon cherche sur Google', () => {
    expect(searchUrl('github.com/scope')).toBe('https://github.com/scope');
    expect(searchUrl('http://localhost.test:8080')).toBe('http://localhost.test:8080');
    expect(searchUrl('météo paris')).toBe(
      'https://www.google.com/search?q=m%C3%A9t%C3%A9o%20paris',
    );
  });
});
