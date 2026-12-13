import type { Place } from '../models';
import { getJson } from './http.service';

interface GeoJsResponse {
  latitude?: string;
  longitude?: string;
  city?: string;
  country?: string;
}

interface IpWhoResponse {
  success: boolean;
  latitude?: number;
  longitude?: number;
  city?: string;
  country?: string;
}

const toPlace = (lat: number, lon: number, city?: string, country?: string): Place | null =>
  Number.isFinite(lat) && Number.isFinite(lon)
    ? {
        lat,
        lon,
        name: city || 'Position approximative',
        country: country ?? '',
        approximate: true,
      }
    : null;

/** Fournisseurs gratuits, sans clé, testés dans l'ordre. */
const PROVIDERS: (() => Promise<Place | null>)[] = [
  async () => {
    const r = await getJson<GeoJsResponse>('https://get.geojs.io/v1/ip/geo.json');
    return toPlace(Number(r.latitude), Number(r.longitude), r.city, r.country);
  },
  async () => {
    const r = await getJson<IpWhoResponse>('https://ipwho.is/?lang=fr');
    return r.success ? toPlace(Number(r.latitude), Number(r.longitude), r.city, r.country) : null;
  },
];

export const ipLocationService = {
  /** Position approximative (ville) déduite de l'adresse IP publique. `null` si tout échoue. */
  async locate(): Promise<Place | null> {
    for (const provider of PROVIDERS) {
      try {
        const place = await provider();
        if (place) return place;
      } catch (e) {
        console.warn('[location] IP', e);
      }
    }
    return null;
  },
};
