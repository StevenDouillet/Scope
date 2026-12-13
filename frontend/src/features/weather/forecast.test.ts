import { describe, expect, it } from 'vitest';
import type { Forecast } from '@/services/api/weatherApi';
import { nextRain, upcomingHours } from './forecast';
import { weatherCondition } from './weatherCodes';

function forecastWith(rain: number[]): Forecast {
  return {
    current: {
      time: '2026-12-14T10:15',
      temperature: 6,
      apparentTemperature: 4,
      humidity: 80,
      windSpeed: 10,
      code: 3,
      isDay: true,
    },
    hourly: rain.map((precipitationProbability, index) => ({
      time: `2026-12-14T${String(8 + index).padStart(2, '0')}:00`,
      temperature: 6,
      precipitationProbability,
    })),
    daily: [],
  };
}

describe('prévision', () => {
  it('commence à l’heure en cours', () => {
    const hours = upcomingHours(forecastWith([0, 0, 0, 0, 0]), 2);

    expect(hours.map((hour) => hour.time)).toEqual(['2026-12-14T10:00', '2026-12-14T11:00']);
  });

  it('signale la première heure pluvieuse au-delà du seuil', () => {
    expect(nextRain(forecastWith([90, 90, 10, 30, 50, 80]))?.time).toBe('2026-12-14T12:00');
    expect(nextRain(forecastWith([0, 0, 10, 20]))).toBeNull();
  });

  it('traduit les codes WMO comme l’existant', () => {
    expect(weatherCondition(0)).toEqual({ label: 'Ensoleillé', icon: 'sun' });
    expect(weatherCondition(0, false)).toEqual({ label: 'Ciel dégagé', icon: 'moon' });
    expect(weatherCondition(65).label).toBe('Forte pluie');
    expect(weatherCondition(96).icon).toBe('storm');
    expect(weatherCondition(42).label).toBe('—');
  });
});
