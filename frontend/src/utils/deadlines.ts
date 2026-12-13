const DAY_MS = 86_400_000;

/** Minuit local du jour donné. */
const startOfDay = (date: Date): number =>
  new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime();

/**
 * Convertit une échéance `AAAA-MM-JJ` en minuit **local** (et non UTC, pour
 * éviter un décalage d'un jour).
 *
 * @returns Le timestamp, ou `null` si le format est invalide.
 */
export function parseDeadline(iso: string): number | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso);
  if (!match) return null;
  return new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3])).getTime();
}

/**
 * Jours calendaires restants avant l'échéance.
 *
 * @returns 0 aujourd'hui, négatif en retard, `null` sans échéance valide.
 */
export function daysUntil(deadline: string | null | undefined, now = new Date()): number | null {
  const time = deadline ? parseDeadline(deadline) : null;
  return time === null ? null : Math.round((time - startOfDay(now)) / DAY_MS);
}

/**
 * Libellé court d'une échéance : « En retard de 4 j », « Hier », « Aujourd'hui »,
 * « Demain », « 18 déc. · J-4 » dans la semaine, sinon « 3 janv. ».
 */
export function deadlineLabel(deadline: string, now = new Date()): string {
  const time = parseDeadline(deadline);
  const days = daysUntil(deadline, now);
  if (time === null || days === null) return deadline;
  if (days < -1) return `En retard de ${String(-days)} j`;
  if (days === -1) return 'Hier';
  if (days === 0) return "Aujourd'hui";
  if (days === 1) return 'Demain';
  const date = new Date(time).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' });
  return days <= 7 ? `${date} · J-${String(days)}` : date;
}

/** Date complète pour l'infobulle : « vendredi 18 décembre 2026 ». */
export function deadlineFullDate(deadline: string): string {
  const time = parseDeadline(deadline);
  if (time === null) return deadline;
  return new Date(time).toLocaleDateString('fr-FR', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });
}

/** Date du jour locale au format `AAAA-MM-JJ` (référence des « Deadlines du mois »). */
export function localIsoDate(now = new Date()): string {
  const pad = (value: number) => String(value).padStart(2, '0');
  return `${String(now.getFullYear())}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

/** Type d'élément d'une échéance. */
export type DeadlineSource = 'task' | 'project' | 'job';

/** Ligne de la carte « Deadlines du mois ». */
export interface DeadlineEntry {
  kind: DeadlineSource;
  id: string;
  title: string;
  deadline: string;
  days: number;
}

interface DeadlineCandidate {
  kind: DeadlineSource;
  id: string;
  title: string;
  deadline: string | null;
}

/**
 * Éléments ouverts dont l'échéance tombe dans `withinDays` jours (retards
 * inclus), les plus proches d'abord puis par titre. Les éléments clos sont
 * exclus par l'appelant.
 */
export function upcomingDeadlines(
  candidates: readonly DeadlineCandidate[],
  now = new Date(),
  withinDays = 31,
): DeadlineEntry[] {
  const entries: DeadlineEntry[] = [];
  for (const candidate of candidates) {
    const days = daysUntil(candidate.deadline, now);
    if (candidate.deadline && days !== null && days <= withinDays)
      entries.push({ ...candidate, deadline: candidate.deadline, days });
  }
  return entries.sort((a, b) => a.days - b.days || a.title.localeCompare(b.title));
}
