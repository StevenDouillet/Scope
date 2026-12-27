import type { KanbanColumn } from '@/components/ui/kanban';
import { labelled, t, type MessageKey } from '@/i18n';
import type {
  Project,
  ProjectPayload,
  ProjectStatus,
  Subtask,
  SubtaskStatus,
} from '@/services/api/projectsApi';

/** Statuts et libellés (sélecteur de la carte, fenêtre d'édition). */
export const PROJECT_STATUSES: readonly { value: ProjectStatus; readonly label: string }[] = [
  labelled('IDEA', 'projects.status.idea'),
  labelled('ACTIVE', 'projects.status.active'),
  labelled('PAUSED', 'projects.status.paused'),
  labelled('DONE', 'projects.status.done'),
];

const COLUMN_LABELS: Record<ProjectStatus, MessageKey> = {
  IDEA: 'projects.column.idea',
  ACTIVE: 'projects.column.active',
  PAUSED: 'projects.column.paused',
  DONE: 'projects.column.done',
};

const COLUMN_COLORS: Record<ProjectStatus, string> = {
  IDEA: 'var(--color-text-muted)',
  ACTIVE: 'var(--color-primary)',
  PAUSED: 'var(--color-warning)',
  DONE: 'var(--color-success)',
};

/** Colonnes du kanban, titres au pluriel. Les projets livrés ont leur propre bandeau. */
export const PROJECT_COLUMNS: readonly KanbanColumn<ProjectStatus>[] = PROJECT_STATUSES.filter(
  (status) => status.value !== 'DONE',
).map((status) => ({
  value: status.value,
  get label() {
    return t(COLUMN_LABELS[status.value]);
  },
  color: COLUMN_COLORS[status.value],
}));

/** Initiales d'un projet pour son logo : « Site TireBreakerz » donne « ST ». */
export function projectInitials(title: string): string {
  const words = title.match(/[\p{L}\p{N}]+/gu) ?? [];
  const [first, second] = words;
  if (!first) return '?';
  return (second ? first.slice(0, 1) + second.slice(0, 1) : first.slice(0, 2)).toUpperCase();
}

/** Longueurs maximales saisies. */
export const PROJECT_TITLE_MAX_LENGTH = 140;
export const SUBTASK_TITLE_MAX_LENGTH = 120;

/** Préfixe des sous-tâches ajoutées à l'écran et pas encore enregistrées. */
const LOCAL_ID_PREFIX = 'local-';
let localSequence = 0;

/** Sous-tâche créée à l'écran, en attente de son identifiant serveur. */
export function localSubtask(title: string, status: SubtaskStatus = 'TODO'): Subtask {
  localSequence += 1;
  return { id: `${LOCAL_ID_PREFIX}${String(localSequence)}`, title, status };
}

const STATUS_ORDER: Record<ProjectStatus, number> = { ACTIVE: 0, IDEA: 1, PAUSED: 2, DONE: 3 };

/**
 * En cours, idées, en pause, finis ; puis ordre choisi sur le kanban ; les projets pas
 * encore placés : les plus récents d'abord.
 * Même ordre que le backend, pour garder l'affichage stable avant sa réponse.
 */
export function sortProjects(projects: readonly Project[]): Project[] {
  return [...projects].sort(
    (a, b) =>
      STATUS_ORDER[a.status] - STATUS_ORDER[b.status] ||
      a.position - b.position ||
      b.createdAt.localeCompare(a.createdAt),
  );
}

/** Avancement d'après les sous-tâches. */
export function progressOf(subtasks: readonly Subtask[]): Project['progress'] {
  const total = subtasks.length;
  const done = subtasks.filter((subtask) => subtask.status === 'DONE').length;
  return { done, total, percent: total ? (done / total) * 100 : 0 };
}

/** État complet d'un projet à envoyer à l'API. */
export function payloadOf(project: Project): ProjectPayload {
  return {
    title: project.title,
    status: project.status,
    deadline: project.deadline,
    subtasks: project.subtasks.map((subtask) => ({
      id: subtask.id.startsWith(LOCAL_ID_PREFIX) ? null : subtask.id,
      title: subtask.title,
      status: subtask.status,
    })),
  };
}
