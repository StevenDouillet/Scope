import { http } from './httpClient';

/** Position géographique en degrés. */
export interface Coordinates {
  lat: number;
  lon: number;
}

/** Lieu affiché dans la carte météo. */
export interface Place extends Coordinates {
  name: string;
  country: string;
  /** Position estimée depuis l'adresse IP (précision ~ ville). */
  approximate?: boolean;
}

export interface CurrentWeather {
  /** Heure locale ISO sans fuseau (« 2026-12-14T10:15 »). */
  time: string;
  temperature: number;
  apparentTemperature: number;
  humidity: number;
  windSpeed: number;
  /** Code météo WMO. */
  code: number;
  isDay: boolean;
}

export interface HourlyPoint {
  time: string;
  temperature: number;
  precipitationProbability: number;
}

export interface DailyForecast {
  /** « AAAA-MM-JJ ». */
  date: string;
  code: number;
  min: number;
  max: number;
  precipitationProbability: number;
  sunrise: string;
  sunset: string;
  uvIndexMax: number | null;
}

/** Prévision Open-Meteo, au format de l'application existante. */
export interface Forecast {
  current: CurrentWeather;
  hourly: HourlyPoint[];
  daily: DailyForecast[];
}

/** Appels HTTP de la météo. Le backend interroge Open-Meteo à chaque appel. */
export const weatherApi = {
  forecast: ({ lat, lon }: Coordinates) => http.get<Forecast>('/weather', { query: { lat, lon } }),

  /** Ville et pays d'une position, déterminés par le serveur (géocodage inverse). */
  place: ({ lat, lon }: Coordinates) =>
    http.get<Pick<Place, 'name' | 'country'>>('/weather/place', { query: { lat, lon } }),
};
