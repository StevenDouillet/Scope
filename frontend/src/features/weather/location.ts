import { t } from '@/i18n';
import { getExternalJson } from '@/services/api/httpClient';
import { weatherApi, type Coordinates, type Place } from '@/services/api/weatherApi';

/** Écart (en degrés, ~5 km) en dessous duquel le lieu connu est réutilisé. */
const SAME_PLACE_DELTA = 0.05;

export const isSamePlace = (a: Coordinates, b: Coordinates): boolean =>
  Math.abs(a.lat - b.lat) < SAME_PLACE_DELTA && Math.abs(a.lon - b.lon) < SAME_PLACE_DELTA;

function devicePosition(): Promise<Coordinates> {
  return new Promise((resolve, reject) => {
    if (!('geolocation' in navigator)) {
      reject(new Error('Géolocalisation non supportée'));
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (position) => {
        resolve({ lat: position.coords.latitude, lon: position.coords.longitude });
      },
      (error) => {
        reject(new Error(error.message));
      },
      { timeout: 8_000, maximumAge: 30 * 60_000 },
    );
  });
}

/** Coordonnées → nom de ville, demandé au serveur. Ne lève jamais. */
export async function placeName(coords: Coordinates): Promise<Pick<Place, 'name' | 'country'>> {
  try {
    return await weatherApi.place(coords);
  } catch {
    return { name: t('weather.place.current'), country: '' };
  }
}

const approximatePlace = (
  lat: number,
  lon: number,
  city?: string,
  country?: string,
): Place | null =>
  Number.isFinite(lat) && Number.isFinite(lon)
    ? {
        lat,
        lon,
        name: city || t('weather.place.approximate'),
        country: country ?? '',
        approximate: true,
      }
    : null;

/** Fournisseurs gratuits, sans clé, essayés dans l'ordre. */
const IP_PROVIDERS: (() => Promise<Place | null>)[] = [
  async () => {
    const r = await getExternalJson<{
      latitude?: string;
      longitude?: string;
      city?: string;
      country?: string;
    }>('https://get.geojs.io/v1/ip/geo.json');
    return approximatePlace(Number(r.latitude), Number(r.longitude), r.city, r.country);
  },
  async () => {
    const r = await getExternalJson<{
      success: boolean;
      latitude?: number;
      longitude?: number;
      city?: string;
      country?: string;
    }>('https://ipwho.is/?lang=fr');
    return r.success
      ? approximatePlace(Number(r.latitude), Number(r.longitude), r.city, r.country)
      : null;
  },
];

/** Position approximative (ville) déduite de l'adresse IP publique ; `null` si tout échoue. */
export async function locateByIp(): Promise<Place | null> {
  for (const provider of IP_PROVIDERS) {
    try {
      const place = await provider();
      if (place) return place;
    } catch {
      // Fournisseur suivant.
    }
  }
  return null;
}

/**
 * Position de l'appareil (GPS / Wi-Fi) ; à défaut, position approximative par
 * adresse IP ; à défaut, dernier lieu connu. `null` si rien n'est disponible.
 *
 * @param known - Dernier lieu connu, réutilisé tel quel si l'appareil n'a pas bougé.
 */
export async function resolvePlace(known: Place | null): Promise<Place | null> {
  try {
    const coords = await devicePosition();
    if (known && !known.approximate && isSamePlace(known, coords)) return known;
    return { ...coords, ...(await placeName(coords)) };
  } catch {
    return (await locateByIp()) ?? known;
  }
}
