import { describe, expect, it } from 'vitest';
import type { EnergyReport } from '@/services/api/energyApi';
import { formatChange, formatKwh, formatWatts, periodLabel, reportColumns } from './energyFormat';

const report = (changes: Partial<EnergyReport>): EnergyReport => ({
  from: '2026-12-30',
  to: '2026-12-30',
  points: [],
  knownDays: 1,
  totalWh: 9271,
  changePercent: null,
  cost: null,
  offPeakPercent: null,
  baseWatts: null,
  baseYearlyCost: null,
  peak: null,
  projection: null,
  insights: {
    detailedDays: 0,
    breakdown: null,
    hourlyWatts: [],
    weekdayWh: [],
    habits: [],
    surges: [],
    highestDay: null,
    lowestDay: null,
  },
  ...changes,
});

describe('présentation de la consommation', () => {
  it('choisit l’unité lisible', () => {
    expect(formatKwh(9271)).toBe('9,3 kWh');
    expect(formatKwh(312_400)).toBe('312 kWh');
    expect(formatWatts(350)).toBe('350 W');
    expect(formatWatts(2720)).toBe('2,7 kW');
    expect([12, -8, 0].map(formatChange)).toEqual(['+12 %', '−8 %', '0 %']);
  });

  it('nomme la période', () => {
    expect(periodLabel('DAY', report({}))).toBe('Mercredi 30 décembre 2026');
    expect(periodLabel('MONTH', report({ from: '2026-12-01', to: '2026-12-31' }))).toBe(
      'Décembre 2026',
    );
    expect(periodLabel('YEAR', report({ from: '2026-01-01', to: '2026-12-31' }))).toBe('2026');
  });

  it('garde l’heure du compteur et signale une mesure manquante', () => {
    const columns = reportColumns(
      'DAY',
      report({
        points: [
          { start: '2026-12-30T04:00+01:00', value: 110 },
          { start: '2026-12-30T04:30+01:00', value: null },
        ],
      }),
    );
    expect(columns.map(({ label, title, value }) => [label, title, value])).toEqual([
      ['4 h', '04:00', 110],
      ['', '04:30 · pas encore reçu', 0],
    ]);
  });
});
