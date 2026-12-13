import type { Coordinates } from '../models';
import { getJson } from './http.service';

interface ReverseGeocodeResponse {
  city?: string;
  locality?: string;
  principalSubdivision?: string;
  countryName?: string;
}

export interface PlaceName {
  name: string;
  country: string;
}

const FALLBACK: PlaceName = { name: 'Position actuelle', country: '' };

export const geocodingService = {
  /** Coordonnées → nom de ville (BigDataCloud, sans clé). Ne lève jamais. */
  async reverse({ lat, lon }: Coordinates): Promise<PlaceName> {
    const url = new URL('https://api.bigdatacloud.net/data/reverse-geocode-client');
    url.search = new URLSearchParams({
      latitude: String(lat),
      longitude: String(lon),
      localityLanguage: 'fr',
    }).toString();
    try {
      const r = await getJson<ReverseGeocodeResponse>(url);
      return {
        name: r.city || r.locality || r.principalSubdivision || FALLBACK.name,
        country: r.countryName ?? '',
      };
    } catch {
      return FALLBACK;
    }
  },
};
