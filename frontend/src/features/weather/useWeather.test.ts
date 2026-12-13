import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  createWebPlatform,
  setPlatformForTesting,
  type PlatformAdapter,
} from '@/platform/platformAdapter';
import { weatherApi, type Forecast } from '@/services/api/weatherApi';
import * as location from './location';
import {
  resetWeatherForTesting,
  useWeather,
  WEATHER_CACHE_KEY,
  WEATHER_CACHE_TTL_MS,
} from './useWeather';

const place = { lat: 48.85, lon: 2.35, name: 'Paris', country: 'France' };
const forecast = (temperature: number): Forecast => ({
  current: {
    time: '2026-12-14T10:15',
    temperature,
    apparentTemperature: temperature,
    humidity: 80,
    windSpeed: 10,
    code: 0,
    isDay: true,
  },
  hourly: [],
  daily: [],
});

describe('météo partagée', () => {
  let store: Map<string, unknown>;

  beforeEach(() => {
    resetWeatherForTesting();
    store = new Map();
    const adapter: PlatformAdapter = {
      ...createWebPlatform(),
      localCache: {
        get: (key) => Promise.resolve(store.get(key) ?? null),
        set: (key, value) => {
          store.set(key, value);
          return Promise.resolve();
        },
      },
    };
    setPlatformForTesting(adapter);
  });

  afterEach(() => {
    setPlatformForTesting(null);
    vi.restoreAllMocks();
  });

  it('affiche un relevé récent sans rien redemander', async () => {
    store.set(WEATHER_CACHE_KEY, { t: Date.now() - 60_000, place, forecast: forecast(12) });
    const resolve = vi.spyOn(location, 'resolvePlace');
    const api = vi.spyOn(weatherApi, 'forecast');
    const weather = useWeather();

    await weather.load();

    expect(weather.status.value).toBe('ready');
    expect(weather.forecast.value?.current.temperature).toBe(12);
    expect(resolve).not.toHaveBeenCalled();
    expect(api).not.toHaveBeenCalled();
  });

  it('rafraîchit un relevé de plus de 20 minutes et le garde', async () => {
    store.set(WEATHER_CACHE_KEY, {
      t: Date.now() - WEATHER_CACHE_TTL_MS - 1,
      place,
      forecast: forecast(12),
    });
    vi.spyOn(location, 'resolvePlace').mockResolvedValue(place);
    vi.spyOn(weatherApi, 'forecast').mockResolvedValue(forecast(15));
    const weather = useWeather();

    await weather.load();

    expect(weather.forecast.value?.current.temperature).toBe(15);
    expect(
      (store.get(WEATHER_CACHE_KEY) as { forecast: Forecast }).forecast.current.temperature,
    ).toBe(15);
  });

  it('garde l’ancien relevé si le service est injoignable', async () => {
    store.set(WEATHER_CACHE_KEY, { t: 0, place, forecast: forecast(12) });
    vi.spyOn(location, 'resolvePlace').mockResolvedValue(place);
    vi.spyOn(weatherApi, 'forecast').mockRejectedValue(new Error('502'));
    const weather = useWeather();

    await weather.load();

    expect(weather.status.value).toBe('ready');
    expect(weather.forecast.value?.current.temperature).toBe(12);
  });

  it('signale l’absence de position ou de service', async () => {
    vi.spyOn(location, 'resolvePlace').mockResolvedValueOnce(null).mockResolvedValueOnce(place);
    vi.spyOn(weatherApi, 'forecast').mockRejectedValue(new Error('502'));
    const weather = useWeather();

    await weather.load();
    expect(weather.status.value).toBe('no-location');

    await weather.load();
    expect(weather.status.value).toBe('error');
  });

  it('regroupe les chargements simultanés', async () => {
    const resolve = vi.spyOn(location, 'resolvePlace').mockResolvedValue(place);
    vi.spyOn(weatherApi, 'forecast').mockResolvedValue(forecast(15));
    const weather = useWeather();

    await Promise.all([weather.load(), useWeather().load()]);

    expect(resolve).toHaveBeenCalledTimes(1);
  });
});
