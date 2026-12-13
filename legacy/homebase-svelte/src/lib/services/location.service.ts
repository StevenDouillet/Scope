import type { Coordinates, Place } from '../models';
import { geocodingService } from './geocoding.service';
import { ipLocationService } from './ip-location.service';
import { localCache } from './local-cache.service';
import { LOCAL_KEYS } from './storage-keys';

/** Écart (en degrés, ~5 km) en dessous duquel on réutilise le lieu en cache. */
const SAME_PLACE_DELTA = 0.05;

export const isSamePlace = (a: Coordinates, b: Coordinates): boolean =>
  Math.abs(a.lat - b.lat) < SAME_PLACE_DELTA && Math.abs(a.lon - b.lon) < SAME_PLACE_DELTA;

function devicePosition(): Promise<Coordinates> {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) return reject(new Error('Géolocalisation non supportée'));
    navigator.geolocation.getCurrentPosition(
      (p) => resolve({ lat: p.coords.latitude, lon: p.coords.longitude }),
      reject,
      { timeout: 8_000, maximumAge: 30 * 60_000 },
    );
  });
}

async function fromDevice(cached: Place | null): Promise<Place> {
  const coords = await devicePosition();
  if (cached && !cached.approximate && isSamePlace(cached, coords)) return cached;
  return { ...coords, ...(await geocodingService.reverse(coords)) };
}

export const locationService = {
  /**
   * Position de l'appareil (GPS / Wi-Fi) ; à défaut, position approximative par IP ;
   * à défaut, dernier lieu connu. `null` si rien n'est disponible.
   */
  async resolvePlace(): Promise<Place | null> {
    const cached = await localCache.get<Place>(LOCAL_KEYS.place);

    let place: Place | null = null;
    try {
      place = await fromDevice(cached);
    } catch (e) {
      const reason = e instanceof GeolocationPositionError ? `code ${e.code} — ${e.message}` : e;
      console.info('[location] Position de l’appareil indisponible, repli sur l’IP :', reason);
      place = await ipLocationService.locate();
    }

    if (!place) return cached;
    await localCache.set(LOCAL_KEYS.place, place);
    return place;
  },
};
