import { describe, expect, it } from 'vitest';
import { dayProgress, isoTime, isoWeek, localIsoDate, longDate, pad2 } from './date';

describe('dates', () => {
  it('calcule la semaine ISO, y compris en début d’année', () => {
    expect(isoWeek(new Date(2026, 11, 14))).toBe(51);
    expect(isoWeek(new Date(2027, 0, 1))).toBe(53);
    expect(isoWeek(new Date(2027, 0, 4))).toBe(1);
  });

  it('formate dates, heures et progression du jour', () => {
    expect(longDate(new Date(2026, 11, 14))).toBe('Lundi 14 décembre 2026');
    expect(isoTime('2026-12-14T09:05')).toBe('09:05');
    expect(isoTime(undefined)).toBe('--:--');
    expect(pad2(7)).toBe('07');
    expect(dayProgress(new Date(2026, 11, 14, 12))).toBe(50);
    expect(localIsoDate(new Date(2026, 0, 5, 23, 59))).toBe('2026-01-05');
  });
});
