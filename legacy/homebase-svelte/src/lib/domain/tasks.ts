import type { Task, TaskFilter, TaskStatus } from '../models';
import { uid } from '../utils/id';

export const TASK_STATUSES: readonly { value: TaskStatus; label: string }[] = [
  { value: 'todo', label: 'À faire' },
  { value: 'doing', label: 'En cours' },
  { value: 'waiting', label: 'En attente' },
  { value: 'done', label: 'Terminée' },
];

export const taskStatusLabel = (status: TaskStatus): string =>
  TASK_STATUSES.find((s) => s.value === status)?.label ?? status;

/** Cycle du badge de statut : À faire → En cours → En attente → À faire. */
export const nextTaskStatus = (status: TaskStatus): TaskStatus =>
  status === 'todo' ? 'doing' : status === 'doing' ? 'waiting' : 'todo';

export const createTask = (
  text: string,
  prio = false,
  now = Date.now(),
  status: TaskStatus = 'todo',
): Task => ({ id: uid(), text: text.trim(), status, prio, created: now });

/** Données v1/v2.0 (`done: boolean`) → statut. */
export function migrateTask(raw: Task & { done?: boolean }): Task {
  const { id, text, prio, created, deadline } = raw;
  const status: TaskStatus = raw.status ?? (raw.done ? 'done' : 'todo');
  return {
    id,
    text,
    prio: !!prio,
    created: created ?? Date.now(),
    status,
    deadline: deadline ?? null,
  };
}

export const filterTasks = (tasks: readonly Task[], filter: TaskFilter): Task[] =>
  tasks.filter((t) =>
    filter === 'all' ? true : filter === 'active' ? t.status !== 'done' : t.status === filter,
  );

const STATUS_ORDER: Record<TaskStatus, number> = { doing: 0, todo: 1, waiting: 2, done: 3 };

/** En cours, à faire, en attente, terminées ; puis prioritaires ; puis les plus récentes. */
export const sortTasks = (tasks: readonly Task[]): Task[] =>
  [...tasks].sort(
    (a, b) =>
      STATUS_ORDER[a.status] - STATUS_ORDER[b.status] ||
      Number(b.prio) - Number(a.prio) ||
      b.created - a.created,
  );

export const defaultTasks = (now = Date.now()): Task[] => [
  createTask('Double-clique sur une tâche pour la modifier', false, now - 2),
  createTask('Clique sur le statut pour passer en cours ou en attente', true, now - 1),
];
