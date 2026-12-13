import { getExternalJson } from '@/services/api/httpClient';
import type { Coordinates, Place } from '@/services/api/weatherApi';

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

interface ReverseGeocodeResponse {
  city?: string;
  locality?: string;
  principalSubdivision?: string;
  countryName?: string;
}

/** Coordonnées → nom de ville (BigDataCloud, sans clé). Ne lève jamais. */
export async function placeName({
  lat,
  lon,
}: Coordinates): Promise<Pick<Place, 'name' | 'country'>> {
  const url = new URL('https://api.bigdatacloud.net/data/reverse-geocode-client');
  url.search = new URLSearchParams({
    latitude: String(lat),
    longitude: String(lon),
    localityLanguage: 'fr',
  }).toString();
  try {
    const response = await getExternalJson<ReverseGeocodeResponse>(url);
    return {
      name:
        response.city || response.locality || response.principalSubdivision || 'Position actuelle',
      country: response.countryName ?? '',
    };
  } catch {
    return { name: 'Position actuelle', country: '' };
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
        name: city || 'Position approximative',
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
