import { intlLocale, t } from '@/i18n';
import type { CalendarColor, CalendarEvent } from '@/services/api/calendarApi';
import { capitalize, localIsoDate } from '@/utils/date';

/** Date locale à midi : aucun changement d'heure ne la fait changer de jour. */
export const dateOf = (iso: string): Date => new Date(`${iso}T12:00:00`);

export function addDays(iso: string, days: number): string {
  const date = dateOf(iso);
  date.setDate(date.getDate() + days);
  return localIsoDate(date);
}

/** Premier jour du mois, décalé de `offset` mois. */
export function monthStart(iso: string, offset = 0): string {
  const date = dateOf(iso);
  return localIsoDate(new Date(date.getFullYear(), date.getMonth() + offset, 1, 12));
}

/** Jours affichés pour un mois : des semaines entières, du lundi au dimanche. */
export function monthGrid(month: string): string[] {
  const weekday = (iso: string) => (dateOf(iso).getDay() + 6) % 7;
  const first = addDays(month, -weekday(month));
  const lastOfMonth = addDays(monthStart(month, 1), -1);
  const last = addDays(lastOfMonth, 6 - weekday(lastOfMonth));
  const days: string[] = [];
  for (let day = first; day <= last; day = addDays(day, 1)) days.push(day);
  return days;
}

/** Événements qui touchent un jour ; l'ordre du serveur est gardé. */
export const eventsOn = (events: readonly CalendarEvent[], day: string): CalendarEvent[] =>
  events.filter((event) => event.firstDay <= day && event.lastDay >= day);

export const eventTitle = (event: CalendarEvent): string => event.title ?? t('calendar.untitled');

const timeOf = (iso: string): string =>
  new Date(iso).toLocaleTimeString(intlLocale(), { hour: '2-digit', minute: '2-digit' });

/** Heure de début affichée un jour donné ; vide si l'événement occupe la journée ou a déjà commencé. */
export const startTime = (event: CalendarEvent, day: string): string =>
  event.startsAt && event.firstDay === day ? timeOf(event.startsAt) : '';

/** « 14:00 – 15:30 », « Toute la journée », ou l'étape d'un événement sur plusieurs jours. */
export function timeText(event: CalendarEvent, day: string): string {
  const { startsAt, endsAt, firstDay, lastDay } = event;
  const ongoing = firstDay < day && lastDay > day;
  if (event.allDay || !startsAt || !endsAt || ongoing) return t('calendar.allDay');
  if (firstDay < day) return t('calendar.until', { time: timeOf(endsAt) });
  if (lastDay > day) return t('calendar.from', { time: timeOf(startsAt) });
  return startsAt === endsAt ? timeOf(startsAt) : `${timeOf(startsAt)} – ${timeOf(endsAt)}`;
}

/** « Aujourd'hui », « Demain », puis « Lundi 4 janvier ». */
export function dayLabel(day: string, today: string): string {
  if (day === today) return t('calendar.today');
  if (day === addDays(today, 1)) return t('calendar.tomorrow');
  return capitalize(
    dateOf(day).toLocaleDateString(intlLocale(), {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
    }),
  );
}

/** « Janvier 2027 ». */
export const monthLabel = (month: string): string =>
  capitalize(dateOf(month).toLocaleDateString(intlLocale(), { month: 'long', year: 'numeric' }));

/** Teinte du thème pour la couleur d'un calendrier. */
export const colorVariable = (color: CalendarColor | undefined): string =>
  `var(--calendar-${(color ?? 'VIOLET').toLowerCase()})`;
