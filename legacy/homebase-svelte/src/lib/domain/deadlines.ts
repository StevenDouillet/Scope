import type { JobApplication, Project, Task } from '../models';

const DAY = 86_400_000;

/** Minuit local du jour donné. */
const startOfDay = (d: Date): number =>
  new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();

/** "2026-12-20" → minuit local (et non UTC, pour éviter un décalage d'un jour). */
export function parseDeadline(iso: string): number | null {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso);
  if (!m) return null;
  return new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3])).getTime();
}

/** Jours restants (0 = aujourd'hui, négatif = en retard). `null` si pas d'échéance. */
export function daysUntil(deadline: string | null | undefined, now = new Date()): number | null {
  const t = deadline ? parseDeadline(deadline) : null;
  return t === null ? null : Math.round((t - startOfDay(now)) / DAY);
}

export function deadlineLabel(deadline: string, now = new Date()): string {
  const t = parseDeadline(deadline);
  const d = daysUntil(deadline, now);
  if (t === null || d === null) return deadline;
  if (d < -1) return `En retard de ${-d} j`;
  if (d === -1) return 'Hier';
  if (d === 0) return "Aujourd'hui";
  if (d === 1) return 'Demain';
  const date = new Date(t).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' });
  return d <= 7 ? `${date} · J-${d}` : date;
}

export type DeadlineSource = 'task' | 'project' | 'job';

export interface DeadlineEntry {
  kind: DeadlineSource;
  id: string;
  title: string;
  deadline: string;
  days: number;
}

/** Éléments ouverts dont l'échéance tombe dans `withinDays` jours (retards inclus), plus proches d'abord. */
export function upcomingDeadlines(
  sources: {
    tasks: readonly Task[];
    projects: readonly Project[];
    jobs: readonly JobApplication[];
  },
  now = new Date(),
  withinDays = 31,
): DeadlineEntry[] {
  const entries: DeadlineEntry[] = [];
  const push = (kind: DeadlineSource, id: string, title: string, deadline?: string | null) => {
    const days = daysUntil(deadline, now);
    if (deadline && days !== null && days <= withinDays)
      entries.push({ kind, id, title, deadline, days });
  };
  for (const t of sources.tasks) if (t.status !== 'done') push('task', t.id, t.text, t.deadline);
  for (const p of sources.projects)
    if (p.status !== 'done') push('project', p.id, p.text, p.deadline);
  for (const j of sources.jobs)
    if (j.status !== 'rejected')
      push('job', j.id, j.role ? `${j.company} · ${j.role}` : j.company, j.deadline);
  return entries.sort((a, b) => a.days - b.days || a.title.localeCompare(b.title));
}
