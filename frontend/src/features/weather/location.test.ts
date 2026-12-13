import { afterEach, describe, expect, it, vi } from 'vitest';
import { resolvePlace } from './location';

function stubGeolocation(position: { lat: number; lon: number } | null): void {
  vi.stubGlobal('navigator', {
    geolocation: {
      getCurrentPosition: (
        ok: (p: { coords: { latitude: number; longitude: number } }) => void,
        fail: (e: { message: string }) => void,
      ) => {
        if (position) ok({ coords: { latitude: position.lat, longitude: position.lon } });
        else fail({ message: 'refusé' });
      },
    },
  });
}

function stubFetch(responses: Record<string, unknown>): ReturnType<typeof vi.fn> {
  const fetchMock = vi.fn((url: string | URL) => {
    const key = Object.keys(responses).find((prefix) => String(url).startsWith(prefix));
    const body = key ? responses[key] : undefined;
    return Promise.resolve(
      body === undefined ? new Response(null, { status: 503 }) : Response.json(body),
    );
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

describe('localisation', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('nomme la position de l’appareil', async () => {
    stubGeolocation({ lat: 45.76, lon: 4.84 });
    stubFetch({
      'https://api.bigdatacloud.net/': { city: 'Lyon', countryName: 'France' },
    });

    await expect(resolvePlace(null)).resolves.toEqual({
      lat: 45.76,
      lon: 4.84,
      name: 'Lyon',
      country: 'France',
    });
  });

  it('réutilise le lieu connu si l’appareil n’a pas bougé', async () => {
    stubGeolocation({ lat: 45.761, lon: 4.841 });
    const fetchMock = stubFetch({});
    const known = { lat: 45.76, lon: 4.84, name: 'Lyon', country: 'France' };

    await expect(resolvePlace(known)).resolves.toBe(known);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('se replie sur l’adresse IP, fournisseur par fournisseur', async () => {
    stubGeolocation(null);
    stubFetch({
      'https://ipwho.is/': {
        success: true,
        latitude: 43.6,
        longitude: 1.44,
        city: 'Toulouse',
        country: 'France',
      },
    });

    await expect(resolvePlace(null)).resolves.toEqual({
      lat: 43.6,
      lon: 1.44,
      name: 'Toulouse',
      country: 'France',
      approximate: true,
    });
  });

  it('garde le dernier lieu connu si tout échoue', async () => {
    stubGeolocation(null);
    stubFetch({});
    const known = { lat: 1, lon: 2, name: 'Ailleurs', country: '' };

    await expect(resolvePlace(known)).resolves.toBe(known);
  });
});
