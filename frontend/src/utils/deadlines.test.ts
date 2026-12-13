import { describe, expect, it } from 'vitest';
import {
  daysUntil,
  deadlineFullDate,
  deadlineLabel,
  localIsoDate,
  upcomingDeadlines,
} from './deadlines';

const NOW = new Date(2026, 11, 14, 18, 30); // 14 déc. 2026, en soirée

describe('échéances', () => {
  it('compte en jours calendaires locaux', () => {
    expect(daysUntil('2026-12-14', NOW)).toBe(0);
    expect(daysUntil('2026-12-15', NOW)).toBe(1);
    expect(daysUntil('2026-12-10', NOW)).toBe(-4);
    expect(daysUntil(null, NOW)).toBeNull();
    expect(daysUntil('n/a', NOW)).toBeNull();
  });

  it('formate comme l’application existante', () => {
    expect(deadlineLabel('2026-12-14', NOW)).toBe("Aujourd'hui");
    expect(deadlineLabel('2026-12-15', NOW)).toBe('Demain');
    expect(deadlineLabel('2026-12-13', NOW)).toBe('Hier');
    expect(deadlineLabel('2026-12-10', NOW)).toBe('En retard de 4 j');
    expect(deadlineLabel('2026-12-18', NOW)).toMatch(/J-4$/);
    expect(deadlineLabel('2027-01-20', NOW)).not.toMatch(/J-/);
  });

  it('donne la date complète en français', () => {
    expect(deadlineFullDate('2026-12-18')).toBe('vendredi 18 décembre 2026');
  });

  it('donne la date locale du jour', () => {
    expect(localIsoDate(new Date(2026, 0, 5, 23, 59))).toBe('2026-01-05');
  });
});

describe('deadlines du mois', () => {
  it('garde les échéances à 31 jours au plus, retards d’abord puis par titre', () => {
    const now = new Date(2026, 11, 14, 9);

    const entries = upcomingDeadlines(
      [
        { kind: 'task', id: '1', title: 'B', deadline: '2026-12-20' },
        { kind: 'job', id: '2', title: 'A', deadline: '2026-12-20' },
        { kind: 'project', id: '3', title: 'Retard', deadline: '2026-12-10' },
        { kind: 'task', id: '4', title: 'Loin', deadline: '2027-02-01' },
        { kind: 'task', id: '5', title: 'Sans', deadline: null },
      ],
      now,
    );

    expect(entries.map((entry) => [entry.title, entry.days])).toEqual([
      ['Retard', -4],
      ['A', 6],
      ['B', 6],
    ]);
  });
});
