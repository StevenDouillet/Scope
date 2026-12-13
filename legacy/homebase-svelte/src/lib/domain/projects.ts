import type { Project, ProjectStatus, Subtask } from '../models';
import { uid } from '../utils/id';

export const PROJECT_STATUSES: readonly { value: ProjectStatus; label: string }[] = [
  { value: 'idea', label: 'Idée' },
  { value: 'active', label: 'En cours' },
  { value: 'paused', label: 'En pause' },
  { value: 'done', label: 'Fini' },
];

export const projectStatusLabel = (status: ProjectStatus): string =>
  PROJECT_STATUSES.find((s) => s.value === status)?.label ?? status;

export const createSubtask = (text: string, done = false): Subtask => ({
  id: uid(),
  text: text.trim(),
  done,
});

export const createProject = (
  text: string,
  subtasks: Subtask[] = [],
  now = Date.now(),
  status: ProjectStatus = 'idea',
): Project => ({ id: uid(), text: text.trim(), status, subtasks, created: now });

export function projectProgress(project: Project): {
  done: number;
  total: number;
  percent: number;
} {
  const total = project.subtasks.length;
  const done = project.subtasks.filter((s) => s.done).length;
  return { done, total, percent: total ? (done / total) * 100 : 0 };
}

const STATUS_ORDER: Record<ProjectStatus, number> = { active: 0, idea: 1, paused: 2, done: 3 };

/** En cours d'abord, puis idées, en pause, finis ; à statut égal, ordre de création. */
export const sortProjects = (projects: readonly Project[]): Project[] =>
  [...projects].sort(
    (a, b) => STATUS_ORDER[a.status] - STATUS_ORDER[b.status] || a.created - b.created,
  );
