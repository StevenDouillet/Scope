/**
 * Jeu de tâches commun aux tests e2e et à la comparaison visuelle avec
 * l'application existante. Les échéances sont relatives au jour du test pour
 * que les libellés (« Demain », « En retard de 3 j ») soient stables.
 */
export interface SampleTask {
  title: string;
  status: 'TODO' | 'DOING' | 'WAITING' | 'DONE';
  priority: boolean;
  /** Décalage en jours par rapport à aujourd'hui, ou `null` sans échéance. */
  deadlineInDays: number | null;
}

export const SAMPLE_TASKS: readonly SampleTask[] = [
  { title: 'TT sondes + frein', status: 'DOING', priority: true, deadlineInDays: 1 },
  { title: 'TT filtre carburant', status: 'TODO', priority: false, deadlineInDays: null },
  { title: 'Montage pneu audi tt', status: 'TODO', priority: false, deadlineInDays: -3 },
  { title: 'Kdo tee shirts', status: 'TODO', priority: true, deadlineInDays: null },
  { title: 'Kdo parents de chat', status: 'WAITING', priority: false, deadlineInDays: 12 },
  { title: 'Prendre un VPS', status: 'DONE', priority: false, deadlineInDays: 2 },
];

/** Date locale `AAAA-MM-JJ` décalée de `days` jours. */
export function isoDateIn(days: number, now = new Date()): string {
  const date = new Date(now.getFullYear(), now.getMonth(), now.getDate() + days);
  const pad = (value: number) => String(value).padStart(2, '0');
  return `${String(date.getFullYear())}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/** Date de création décroissante : la première tâche du jeu est la plus récente. */
export function createdAtOf(index: number): number {
  return Date.UTC(2026, 11, 14, 12, 0, 0) - index * 60_000;
}
