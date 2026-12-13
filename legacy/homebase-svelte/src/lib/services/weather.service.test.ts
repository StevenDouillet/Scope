import { describe, expect, it } from 'vitest';
import {
  buildForecastUrl,
  nextRain,
  toForecast,
  upcomingHours,
  type OpenMeteoResponse,
} from './weather.service';

const raw: OpenMeteoResponse = {
  current: {
    time: '2026-12-06T10:15',
    temperature_2m: 4.6,
    apparent_temperature: 1.2,
    relative_humidity_2m: 80,
    weather_code: 3,
    wind_speed_10m: 12,
    is_day: 1,
  },
  hourly: {
    time: Array.from({ length: 24 }, (_, h) => `2026-12-06T${String(h).padStart(2, '0')}:00`),
    temperature_2m: Array.from({ length: 24 }, (_, h) => h),
    precipitation_probability: Array.from({ length: 24 }, (_, h) => (h === 14 ? 70 : null)),
  },
  daily: {
    time: ['2026-12-06'],
    weather_code: [3],
    temperature_2m_max: [8],
    temperature_2m_min: [1],
    sunrise: ['2026-12-06T08:06'],
    sunset: ['2026-12-06T16:56'],
    precipitation_probability_max: [null],
    uv_index_max: [1.4],
  },
};

describe('weather.service', () => {
  it('construit l’URL avec les coordonnées', () => {
    const url = buildForecastUrl({ lat: 45.76, lon: 4.84 });
    expect(url.searchParams.get('latitude')).toBe('45.76');
    expect(url.searchParams.get('timezone')).toBe('auto');
  });

  it('convertit la réponse brute en modèle', () => {
    const f = toForecast(raw);
    expect(f.current).toMatchObject({ temperature: 4.6, isDay: true, code: 3 });
    expect(f.hourly[3]).toEqual({
      time: '2026-12-06T03:00',
      temperature: 3,
      precipitationProbability: 0,
    });
    expect(f.daily[0]).toMatchObject({
      min: 1,
      max: 8,
      precipitationProbability: 0,
      uvIndexMax: 1.4,
    });
  });

  it('démarre les prochaines heures à l’heure courante', () => {
    const hours = upcomingHours(toForecast(raw), 3);
    expect(hours.map((h) => h.time)).toEqual([
      '2026-12-06T10:00',
      '2026-12-06T11:00',
      '2026-12-06T12:00',
    ]);
  });

  it('détecte la prochaine pluie significative', () => {
    expect(nextRain(toForecast(raw))?.time).toBe('2026-12-06T14:00');
  });
});
