import { weatherCondition } from '../domain/weather-codes';
import type { Forecast, Place } from '../models';
import { localCache } from '../services/local-cache.service';
import { locationService } from '../services/location.service';
import { LOCAL_KEYS } from '../services/storage-keys';
import { nextRain, weatherService } from '../services/weather.service';

const CACHE_TTL_MS = 20 * 60_000;

interface CachedWeather {
  t: number;
  place: Place;
  forecast: Forecast;
}

export type WeatherStatus = 'loading' | 'ready' | 'no-location' | 'error';
export type WeatherRange = '24h' | '7d';

class WeatherStore {
  status = $state<WeatherStatus>('loading');
  place = $state<Place | null>(null);
  forecast = $state<Forecast | null>(null);
  range = $state<WeatherRange>('24h');

  readonly condition = $derived(
    this.forecast
      ? weatherCondition(this.forecast.current.code, this.forecast.current.isDay)
      : null,
  );
  readonly today = $derived(this.forecast?.daily[0] ?? null);
  readonly rain = $derived(this.forecast ? nextRain(this.forecast) : null);

  /** Affiche le cache immédiatement, puis rafraîchit s'il a plus de 20 min. */
  async load(): Promise<void> {
    const cached = await localCache.get<CachedWeather>(LOCAL_KEYS.weather);
    if (cached?.forecast) {
      this.place = cached.place;
      this.forecast = cached.forecast;
      this.status = 'ready';
      if (Date.now() - cached.t < CACHE_TTL_MS) return;
    }

    const place = await locationService.resolvePlace();
    if (!place) {
      if (!this.forecast) this.status = 'no-location';
      return;
    }

    try {
      const forecast = await weatherService.getForecast(place);
      this.place = place;
      this.forecast = forecast;
      this.status = 'ready';
      await localCache.set<CachedWeather>(LOCAL_KEYS.weather, { t: Date.now(), place, forecast });
    } catch (e) {
      console.warn('[weather]', e);
      if (!this.forecast) this.status = 'error';
    }
  }
}

export const weatherStore = new WeatherStore();
