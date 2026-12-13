/**
 * Prévision fixe partagée par les tests e2e et la comparaison visuelle :
 * mêmes valeurs des deux côtés, pas d'appel réel à Open-Meteo.
 */
export const SAMPLE_PLACE = { lat: 48.85, lon: 2.35, name: 'Paris', country: 'France' };

const day = '2026-12-14';
const temperatures = [
  6.1, 6.4, 7.0, 7.8, 8.6, 9.1, 9.4, 9.0, 8.2, 7.4, 6.9, 6.5, 6.2, 5.9, 5.6, 5.4, 5.1, 4.9, 4.7,
  4.6, 4.5, 4.4, 4.6, 5.0, 5.6, 6.3, 7.1, 7.9, 8.4, 8.8,
];
const rain = [
  5, 5, 10, 10, 15, 20, 30, 45, 60, 55, 40, 30, 20, 10, 5, 5, 0, 0, 0, 5, 10, 10, 15, 20, 20, 15,
  10, 5, 5, 0,
];

function hourAt(index: number): string {
  const date = new Date(Date.UTC(2026, 11, 14, 10 + index));
  return date.toISOString().slice(0, 16);
}

export const SAMPLE_FORECAST = {
  current: {
    time: `${day}T10:15`,
    temperature: 6.3,
    apparentTemperature: 3.8,
    humidity: 82,
    windSpeed: 14.6,
    code: 3,
    isDay: true,
  },
  hourly: temperatures.map((temperature, index) => ({
    time: hourAt(index),
    temperature,
    precipitationProbability: rain[index] ?? 0,
  })),
  daily: [
    [day, 61, 4.4, 9.4, 60],
    ['2026-12-15', 3, 3.1, 8.8, 20],
    ['2026-12-16', 2, 1.9, 7.5, 10],
    ['2026-12-17', 0, -0.6, 6.2, 0],
    ['2026-12-18', 45, 0.4, 5.1, 5],
    ['2026-12-19', 71, -1.8, 2.9, 70],
    ['2026-12-20', 80, 2.2, 8.0, 55],
  ].map(([date, code, min, max, precipitationProbability]) => ({
    date: String(date),
    code: Number(code),
    min: Number(min),
    max: Number(max),
    precipitationProbability: Number(precipitationProbability),
    sunrise: `${String(date)}T08:35`,
    sunset: `${String(date)}T16:55`,
    uvIndexMax: 1,
  })),
};
