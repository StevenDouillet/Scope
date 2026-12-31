import { describe, expect, it } from 'vitest';
import type { CalendarEvent } from '@/services/api/calendarApi';
import { addDays } from '@/utils/date';
import { dayLabel, eventsOn, monthGrid, monthStart, timeText } from './calendarDays';

const event = (changes: Partial<CalendarEvent>): CalendarEvent => ({
  id: 'e1',
  sourceId: 's1',
  title: 'Voyage',
  location: null,
  description: null,
  allDay: false,
  startsAt: new Date('2027-01-04T14:00:00').toISOString(),
  endsAt: new Date('2027-01-04T15:30:00').toISOString(),
  firstDay: '2027-01-04',
  lastDay: '2027-01-04',
  ...changes,
});

describe('jours du calendrier', () => {
  it('affiche des semaines entières, du lundi au dimanche', () => {
    const january = monthGrid('2027-01-01');
    expect(january).toHaveLength(35);
    expect(january[0]).toBe('2026-12-28');
    expect(january.at(-1)).toBe('2027-01-31');
    expect(monthGrid('2027-02-01')).toHaveLength(28);
  });

  it('passe les changements d’heure et d’année sans sauter de jour', () => {
    expect(addDays('2027-03-27', 2)).toBe('2027-03-29');
    expect(new Set(monthGrid('2027-10-01')).size).toBe(monthGrid('2027-10-01').length);
    expect(monthStart('2026-12-31', 1)).toBe('2027-01-01');
  });

  it('montre un événement chaque jour qu’il occupe, avec l’heure utile', () => {
    const trip = event({
      endsAt: new Date('2027-01-06T10:00:00').toISOString(),
      lastDay: '2027-01-06',
    });
    expect(eventsOn([trip], '2027-01-05')).toEqual([trip]);
    expect(eventsOn([trip], '2027-01-07')).toEqual([]);
    expect(timeText(trip, '2027-01-04')).toBe('Dès 14:00');
    expect(timeText(trip, '2027-01-05')).toBe('Toute la journée');
    expect(timeText(trip, '2027-01-06')).toBe('Jusqu’à 10:00');
    expect(timeText(event({}), '2027-01-04')).toBe('14:00 – 15:30');
  });

  it('nomme les jours proches', () => {
    expect(dayLabel('2027-01-04', '2027-01-04')).toBe('Aujourd’hui');
    expect(dayLabel('2027-01-05', '2027-01-04')).toBe('Demain');
    expect(dayLabel('2027-01-06', '2027-01-04')).toBe('Mercredi 6 janvier');
  });
});
