import type { Tag } from '@/features/workitems/tags';
import { http } from './httpClient';

/** Colonne du kanban des tâches. */
export type TaskStatus = 'TODO' | 'DOING' | 'WAITING' | 'DONE';

/** Tâche renvoyée par l'API. */
export interface Task {
  id: string;
  title: string;
  status: TaskStatus;
  priority: boolean;
  /** Échéance `AAAA-MM-JJ`, ou `null`. */
  deadline: string | null;
  /** Vrai si la tâche est terminée. */
  closed: boolean;
  /** Rang dans la colonne du kanban ; 0 = pas placée, en tête. */
  position: number;
  tags: Tag[];
  createdAt: string;
  updatedAt: string;
}

/** Champs modifiables d'une tâche (l'API remplace l'état complet). */
export type TaskChanges = Pick<Task, 'title' | 'status' | 'priority' | 'deadline'>;

/** Appels HTTP de la page Tâches. */
export const tasksApi = {
  /** Tâches de l'utilisateur, déjà triées pour l'affichage. */
  list: () => http.get<Task[]>('/tasks'),

  create: (title: string, priority: boolean, status: TaskStatus) =>
    http.post<Task>('/tasks', { title, priority, status }),

  update: (id: string, changes: TaskChanges) => http.put<Task>(`/tasks/${id}`, changes),

  remove: (id: string) => http.delete<undefined>(`/tasks/${id}`),
};
