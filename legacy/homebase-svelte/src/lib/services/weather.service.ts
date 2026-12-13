import type { Coordinates, Forecast, HourlyPoint } from '../models';
import { getJson } from './http.service';

const FORECAST_URL = 'https://api.open-meteo.com/v1/forecast';

/** Réponse brute d'Open-Meteo (seulement les champs demandés). */
export interface OpenMeteoResponse {
  current: {
    time: string;
    temperature_2m: number;
    apparent_temperature: number;
    relative_humidity_2m: number;
    weather_code: number;
    wind_speed_10m: number;
    is_day: 0 | 1;
  };
  hourly: {
    time: string[];
    temperature_2m: number[];
    precipitation_probability: (number | null)[];
  };
  daily: {
    time: string[];
    weather_code: number[];
    temperature_2m_max: number[];
    temperature_2m_min: number[];
    sunrise: string[];
    sunset: string[];
    precipitation_probability_max: (number | null)[];
    uv_index_max: (number | null)[];
  };
}

export function buildForecastUrl({ lat, lon }: Coordinates): URL {
  const url = new URL(FORECAST_URL);
  url.search = new URLSearchParams({
    latitude: String(lat),
    longitude: String(lon),
    current:
      'temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day',
    hourly: 'temperature_2m,precipitation_probability',
    daily:
      'weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_probability_max,uv_index_max',
    timezone: 'auto',
    forecast_days: '7',
  }).toString();
  return url;
}

/** Convertit la réponse brute en modèle applicatif. */
export function toForecast(raw: OpenMeteoResponse): Forecast {
  const { current: c, hourly: h, daily: d } = raw;
  return {
    current: {
      time: c.time,
      temperature: c.temperature_2m,
      apparentTemperature: c.apparent_temperature,
      humidity: c.relative_humidity_2m,
      windSpeed: c.wind_speed_10m,
      code: c.weather_code,
      isDay: c.is_day === 1,
    },
    hourly: h.time.map((time, i) => ({
      time,
      temperature: h.temperature_2m[i] ?? 0,
      precipitationProbability: h.precipitation_probability[i] ?? 0,
    })),
    daily: d.time.map((date, i) => ({
      date,
      code: d.weather_code[i] ?? 0,
      min: d.temperature_2m_min[i] ?? 0,
      max: d.temperature_2m_max[i] ?? 0,
      precipitationProbability: d.precipitation_probability_max[i] ?? 0,
      sunrise: d.sunrise[i] ?? '',
      sunset: d.sunset[i] ?? '',
      uvIndexMax: d.uv_index_max[i] ?? null,
    })),
  };
}

/** Les `count` prochaines heures à partir de l'heure courante. */
export function upcomingHours(forecast: Forecast, count: number): HourlyPoint[] {
  const nextIndex = forecast.hourly.findIndex((p) => p.time > forecast.current.time);
  const start = Math.max(0, nextIndex - 1);
  return forecast.hourly.slice(start, start + count);
}

/** Première heure (dans les 12 prochaines) avec un risque de pluie ≥ seuil. */
export function nextRain(forecast: Forecast, threshold = 50): HourlyPoint | null {
  return upcomingHours(forecast, 12).find((p) => p.precipitationProbability >= threshold) ?? null;
}

export const weatherService = {
  async getForecast(coords: Coordinates): Promise<Forecast> {
    return toForecast(await getJson<OpenMeteoResponse>(buildForecastUrl(coords)));
  },
};
