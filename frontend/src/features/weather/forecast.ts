import type { Forecast, HourlyPoint } from '@/services/api/weatherApi';

/** Seuil de risque de pluie (%) qui déclenche l'alerte « Pense au parapluie ». */
export const RAIN_THRESHOLD = 50;

/** Les `count` prochaines heures, en commençant par l'heure en cours. */
export function upcomingHours(forecast: Forecast, count: number): HourlyPoint[] {
  const nextIndex = forecast.hourly.findIndex((point) => point.time > forecast.current.time);
  const start = Math.max(0, nextIndex - 1);
  return forecast.hourly.slice(start, start + count);
}

/** Première heure, dans les 12 prochaines, avec un risque de pluie ≥ `threshold`. */
export function nextRain(forecast: Forecast, threshold = RAIN_THRESHOLD): HourlyPoint | null {
  return (
    upcomingHours(forecast, 12).find((point) => point.precipitationProbability >= threshold) ?? null
  );
}
