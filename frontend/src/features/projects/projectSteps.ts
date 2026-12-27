import type { KanbanColumn } from '@/components/ui/kanban';
import { t, type MessageKey } from '@/i18n';
import type { Subtask, SubtaskStatus } from '@/services/api/projectsApi';

const column = (
  value: SubtaskStatus,
  label: MessageKey,
  color: string,
): KanbanColumn<SubtaskStatus> => ({
  value,
  get label() {
    return t(label);
  },
  color,
});

/** Colonnes du kanban d'un projet. */
export const STEP_COLUMNS: readonly KanbanColumn<SubtaskStatus>[] = [
  column('TODO', 'projects.board.column.todo', 'var(--color-text-muted)'),
  column('ACTIVE', 'projects.board.column.active', 'var(--color-primary)'),
  column('DONE', 'projects.board.column.done', 'var(--color-success)'),
];

/** Nombre d'étapes qui ne sont pas terminées. */
export function openStepCount(steps: readonly Subtask[]): number {
  return steps.filter((step) => step.status !== 'DONE').length;
}

/** Travail restant d'un projet : « 3 à faire · 1 en cours », ou `null` s'il n'y en a pas. */
export function remainingSteps(steps: readonly Subtask[]): string | null {
  const count = (status: SubtaskStatus) => steps.filter((step) => step.status === status).length;
  const todo = count('TODO');
  const active = count('ACTIVE');
  const parts = [
    ...(todo ? [t('projects.board.todoCount', { count: todo })] : []),
    ...(active ? [t('projects.board.activeCount', { count: active })] : []),
  ];
  return parts.length ? parts.join(' · ') : null;
}
