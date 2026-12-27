import type { Tag } from '@/features/workitems/tags';
import { http } from './httpClient';

/** Colonne du kanban des projets. */
export type ProjectStatus = 'IDEA' | 'ACTIVE' | 'PAUSED' | 'DONE';

/** Colonne du kanban d'un projet. */
export type SubtaskStatus = 'TODO' | 'ACTIVE' | 'DONE';

/** Sous-tâche d'un projet. */
export interface Subtask {
  id: string;
  title: string;
  status: SubtaskStatus;
}

/** Projet renvoyé par l'API. */
export interface Project {
  id: string;
  title: string;
  status: ProjectStatus;
  /** Échéance `AAAA-MM-JJ`, ou `null`. */
  deadline: string | null;
  /** Logo en « data URL », ou `null` pour afficher les initiales. */
  logo: string | null;
  /** Vrai si le projet est fini. */
  closed: boolean;
  /** Rang dans la colonne du kanban ; 0 = pas placée, en tête. */
  position: number;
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
  status: SubtaskStatus;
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

  create: (title: string, status: ProjectStatus) =>
    http.post<Project>('/projects', { title, status }),

  update: (id: string, payload: ProjectPayload) => http.put<Project>(`/projects/${id}`, payload),

  /** Remplace le logo, ou le retire avec `null`. */
  setLogo: (id: string, logo: string | null) =>
    logo
      ? http.put<Project>(`/projects/${id}/logo`, { logo })
      : http.delete<Project>(`/projects/${id}/logo`),

  remove: (id: string) => http.delete<undefined>(`/projects/${id}`),
};
