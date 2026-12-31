import { intlLocale } from '@/i18n';

export const capitalize = (text: string): string => text.charAt(0).toUpperCase() + text.slice(1);

/** Jour abrégé, avec majuscule : « Lun. » (français), « Mon » (anglais). */
export const shortDayName = (date: Date): string =>
  capitalize(date.toLocaleDateString(intlLocale(), { weekday: 'short' }));

/** « Lundi 14 décembre 2026 » (français), « Monday, December 14, 2026 » (anglais). */
export const longDate = (date: Date): string =>
  capitalize(
    date.toLocaleDateString(intlLocale(), {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric',
    }),
  );

/** Heure d'une date ISO locale : « 2026-12-06T14:30 » → « 14:30 ». */
export const isoTime = (iso: string | undefined): string => (iso ? iso.slice(11, 16) : '--:--');

/** Nombre sur deux chiffres (« 03 »). */
export const pad2 = (value: number): string => String(value).padStart(2, '0');

/** Numéro de semaine ISO 8601. */
export function isoWeek(date: Date): number {
  const day = new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()));
  const weekday = day.getUTCDay() || 7;
  day.setUTCDate(day.getUTCDate() + 4 - weekday);
  const yearStart = new Date(Date.UTC(day.getUTCFullYear(), 0, 1));
  return Math.ceil(((day.getTime() - yearStart.getTime()) / 86_400_000 + 1) / 7);
}

/** Part de la journée écoulée, en pourcentage. */
export const dayProgress = (date: Date): number =>
  ((date.getHours() * 3600 + date.getMinutes() * 60 + date.getSeconds()) / 86_400) * 100;

/** Date locale `AAAA-MM-JJ` (et non UTC : autour de minuit, le jour doit être celui de l'utilisateur). */
export const localIsoDate = (date: Date): string =>
  `${String(date.getFullYear())}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`;

/** Date locale à midi : aucun changement d'heure ne la fait changer de jour. */
export const dateOf = (iso: string): Date => new Date(`${iso}T12:00:00`);

export function addDays(iso: string, days: number): string {
  const date = dateOf(iso);
  date.setDate(date.getDate() + days);
  return localIsoDate(date);
}

/** « Janvier 2027 ». */
export const monthLabel = (month: string): string =>
  capitalize(dateOf(month).toLocaleDateString(intlLocale(), { month: 'long', year: 'numeric' }));
