import type { KanbanColumn } from '@/components/ui/kanban';
import { labelled, t } from '@/i18n';
import type { Task, TaskChanges, TaskStatus } from '@/services/api/tasksApi';

/** Statuts et libellés, dans l'ordre des colonnes. */
export const TASK_STATUSES: readonly { value: TaskStatus; readonly label: string }[] = [
  labelled('TODO', 'tasks.status.todo'),
  labelled('DOING', 'tasks.status.doing'),
  labelled('WAITING', 'tasks.status.waiting'),
  labelled('DONE', 'tasks.status.done'),
];

const COLUMN_COLORS: Record<TaskStatus, string> = {
  TODO: 'var(--color-text-muted)',
  DOING: 'var(--color-primary)',
  WAITING: 'var(--color-info)',
  DONE: 'var(--color-success)',
};

/** Colonnes du kanban ; la dernière s'intitule « Terminées ». */
export const TASK_COLUMNS: readonly KanbanColumn<TaskStatus>[] = TASK_STATUSES.map((status) => ({
  value: status.value,
  get label() {
    return status.value === 'DONE' ? t('tasks.column.done') : status.label;
  },
  color: COLUMN_COLORS[status.value],
}));

/** Longueur maximale d'un titre saisi. */
export const TASK_TITLE_MAX_LENGTH = 140;

const STATUS_ORDER: Record<TaskStatus, number> = { DOING: 0, TODO: 1, WAITING: 2, DONE: 3 };

/**
 * En cours, à faire, en attente, terminées ; puis ordre choisi sur le kanban ; les cartes
 * pas encore placées : prioritaires, puis les plus récentes.
 * Même ordre que le backend : utilisé pour garder l'affichage stable après une
 * modification locale, avant la réponse du serveur.
 */
export function sortTasks(tasks: readonly Task[]): Task[] {
  return [...tasks].sort(
    (a, b) =>
      STATUS_ORDER[a.status] - STATUS_ORDER[b.status] ||
      a.position - b.position ||
      Number(b.priority) - Number(a.priority) ||
      b.createdAt.localeCompare(a.createdAt),
  );
}

/** État modifiable d'une tâche, base d'un envoi complet à l'API. */
export function changesOf(task: Task): TaskChanges {
  return {
    title: task.title,
    status: task.status,
    priority: task.priority,
    deadline: task.deadline,
  };
}

/** Bouton de statut de la vue d'ensemble : à faire → en cours → en attente → à faire. */
export const nextTaskStatus = (status: TaskStatus): TaskStatus =>
  status === 'TODO' ? 'DOING' : status === 'DOING' ? 'WAITING' : 'TODO';

export const taskStatusLabel = (status: TaskStatus): string =>
  TASK_STATUSES.find((entry) => entry.value === status)?.label ?? status;
