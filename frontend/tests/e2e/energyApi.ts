import type { Page } from '@playwright/test';
import { isoDateIn } from '../support/sampleTasks';

/**
 * Faux serveur de l'énergie, avec deux jours connus : hier et avant-hier. Le jeton
 * « refused » est rejeté, comme un jeton expiré.
 *
 * @param connected - Vrai pour partir avec un compteur déjà relié.
 */
export async function installEnergyApi(page: Page, connected = true): Promise<void> {
  const yesterday = isoDateIn(-1);
  const newMeter = () => ({
    pointId: '1234',
    accessUntil: '2029-01-01T00:00:00Z',
    firstDay: isoDateIn(-2),
    lastDay: yesterday,
    lastLoadDay: yesterday,
    tariff: null as unknown,
    problem: null,
  });
  let meter = connected ? newMeter() : null;

  await page.route('**/api/v1/energy/sync', (route) => route.fulfill({ json: { meter } }));
  await page.route('**/api/v1/energy/meter', (route) => {
    const request = route.request();
    if (request.method() === 'DELETE') {
      meter = null;
      return route.fulfill({ status: 204 });
    }
    if (request.method() === 'PUT') {
      const { token } = request.postDataJSON() as { token: string };
      if (token === 'refused') {
        return route.fulfill({
          status: 422,
          contentType: 'application/problem+json',
          json: { status: 422, title: 'Compteur illisible', detail: 'Ce jeton a expiré.' },
        });
      }
      meter = newMeter();
    }
    return route.fulfill({ json: { meter } });
  });
  await page.route('**/api/v1/energy/tariff', (route) => {
    if (meter) meter.tariff = route.request().postDataJSON();
    return route.fulfill({ json: { meter } });
  });
  await page.route('**/api/v1/energy/report?**', (route) => {
    const query = new URL(route.request().url()).searchParams;
    const byDay = query.get('period') === 'DAY';
    const day = query.get('date') ?? yesterday;
    const known = [isoDateIn(-2), yesterday];
    const halfHour = (index: number) =>
      `${day}T${String(Math.floor(index / 2)).padStart(2, '0')}:${index % 2 ? '30' : '00'}+01:00`;
    return route.fulfill({
      json: {
        from: byDay ? day : known[0],
        to: byDay ? day : yesterday,
        points: byDay
          ? Array.from({ length: 48 }, (_, index) => ({
              start: halfHour(index),
              value: 150 + (index % 12) * 180,
            }))
          : known.map((start) => ({ start, value: 9200 })),
        knownDays: byDay ? 1 : 2,
        totalWh: byDay ? 9200 : 18_400,
        changePercent: -8,
        cost: meter?.tariff ? { energy: 3.71, subscription: 1.03, total: 4.74 } : null,
        offPeakPercent: null,
        baseWatts: 150,
        baseYearlyCost: 282,
        projection: byDay ? null : { wh: 285_000, cost: 74 },
        insights: {
          detailedDays: byDay ? 1 : 2,
          breakdown: { permanent: 39, surges: 44, other: 17 },
          hourlyWatts: Array.from({ length: 24 }, (_, hour) => 200 + (hour % 8) * 120),
          weekdayWh: [8200, 7900, 8600, 8100, 9000, 11_200, 12_400],
          habits: [{ start: '23:00:00', end: '01:00:00', watts: 2100 }],
          surges: [
            { start: `${yesterday}T19:00+01:00`, end: `${yesterday}T21:00+01:00`, wh: 4100 },
            {
              start: `${isoDateIn(-2)}T12:00+01:00`,
              end: `${isoDateIn(-2)}T13:00+01:00`,
              wh: 2300,
            },
          ],
          highestDay: byDay ? null : { day: yesterday, wh: 9900 },
          lowestDay: byDay ? null : { day: isoDateIn(-2), wh: 8500 },
        },
        peak: { at: `${yesterday}T19:42:00+01:00`, va: 4200 },
      },
    });
  });
}
