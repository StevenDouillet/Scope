import { computed, ref } from 'vue';
import { platform } from '@/platform/platformAdapter';
import { weatherApi, type Forecast, type Place } from '@/services/api/weatherApi';
import { nextRain } from './forecast';
import { resolvePlace } from './location';
import { weatherCondition } from './weatherCodes';

/**
 * Exception au « zéro cache » (ADR 0003) : le dernier relevé est gardé sur la
 * machine et affiché tout de suite ; il est rafraîchi s'il a plus de 20 minutes.
 */
export const WEATHER_CACHE_TTL_MS = 20 * 60_000;
export const WEATHER_CACHE_KEY = 'scope.weather';
export const PLACE_CACHE_KEY = 'scope.place';

export type WeatherStatus = 'loading' | 'ready' | 'no-location' | 'error';
export type WeatherRange = '24h' | '7d';

interface CachedWeather {
  t: number;
  place: Place;
  forecast: Forecast;
}

const isCachedWeather = (value: unknown): value is CachedWeather =>
  typeof value === 'object' &&
  value !== null &&
  'forecast' in value &&
  'place' in value &&
  't' in value;

const isPlace = (value: unknown): value is Place =>
  typeof value === 'object' &&
  value !== null &&
  'lat' in value &&
  'lon' in value &&
  'name' in value;

// État partagé entre la vue d'ensemble et la page Météo : un seul relevé à l'écran.
const status = ref<WeatherStatus>('loading');
const place = ref<Place | null>(null);
const forecast = ref<Forecast | null>(null);
const range = ref<WeatherRange>('24h');
let pending: Promise<void> | null = null;

async function refresh(): Promise<void> {
  const cache = platform().localCache;
  const cached = await cache.get(WEATHER_CACHE_KEY);
  if (isCachedWeather(cached)) {
    place.value = cached.place;
    forecast.value = cached.forecast;
    status.value = 'ready';
    if (Date.now() - cached.t < WEATHER_CACHE_TTL_MS) return;
  }

  const known = await cache.get(PLACE_CACHE_KEY);
  const resolved = await resolvePlace(isPlace(known) ? known : null);
  if (!resolved) {
    if (!forecast.value) status.value = 'no-location';
    return;
  }
  await cache.set(PLACE_CACHE_KEY, resolved);

  try {
    const fresh = await weatherApi.forecast(resolved);
    place.value = resolved;
    forecast.value = fresh;
    status.value = 'ready';
    await cache.set(WEATHER_CACHE_KEY, { t: Date.now(), place: resolved, forecast: fresh });
  } catch {
    if (!forecast.value) status.value = 'error';
  }
}

/** Météo locale partagée par les cartes de la vue d'ensemble et la page Météo. */
export function useWeather() {
  /** Charge (ou rafraîchit) le relevé ; les appels simultanés sont regroupés. */
  function load(): Promise<void> {
    pending ??= refresh().finally(() => {
      pending = null;
    });
    return pending;
  }

  const condition = computed(() =>
    forecast.value
      ? weatherCondition(forecast.value.current.code, forecast.value.current.isDay)
      : null,
  );
  const today = computed(() => forecast.value?.daily[0] ?? null);
  const rain = computed(() => (forecast.value ? nextRain(forecast.value) : null));

  return { status, place, forecast, range, condition, today, rain, load };
}

/** Remet l'état partagé à zéro (tests uniquement). */
export function resetWeatherForTesting(): void {
  status.value = 'loading';
  place.value = null;
  forecast.value = null;
  range.value = '24h';
  pending = null;
}
