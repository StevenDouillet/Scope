import type { Tag } from '@/features/workitems/tags';
import { http } from './httpClient';

/** Colonne du kanban des projets. */
export type ProjectStatus = 'IDEA' | 'ACTIVE' | 'PAUSED' | 'DONE';

/** Sous-tâche d'un projet. */
export interface Subtask {
  id: string;
  title: string;
  done: boolean;
}

/** Projet renvoyé par l'API. */
export interface Project {
  id: string;
  title: string;
  status: ProjectStatus;
  /** Échéance `AAAA-MM-JJ`, ou `null`. */
  deadline: string | null;
  /** Vrai si le projet est fini. */
  closed: boolean;
  subtasks: Subtask[];
  progress: { done: number; total: number; percent: number };
  tags: Tag[];
  createdAt: string;
  updatedAt: string;
}

/** Sous-tâche envoyée à l'API : sans identifiant, elle est créée. */
export interface SubtaskPayload {
  id: string | null;
  title: string;
  done: boolean;
}

/** État complet d'un projet envoyé à l'API (sous-tâches dans l'ordre). */
export interface ProjectPayload {
  title: string;
  status: ProjectStatus;
  deadline: string | null;
  subtasks: SubtaskPayload[];
}

/** Appels HTTP de la page Projets. */
export const projectsApi = {
  /** Projets de l'utilisateur, déjà triés pour l'affichage. */
  list: () => http.get<Project[]>('/projects'),

  create: (title: string) => http.post<Project>('/projects', { title }),

  update: (id: string, payload: ProjectPayload) => http.put<Project>(`/projects/${id}`, payload),

  remove: (id: string) => http.delete<undefined>(`/projects/${id}`),
};
