import type { TagCount } from '@/features/workitems/tags';
import { http } from './httpClient';

/** Type d'élément de travail, comme côté serveur. */
export type WorkItemType = 'TASK' | 'PROJECT' | 'JOB_APPLICATION';

/** Échéance proche renvoyée par `GET /work-items/deadlines`. */
export interface UpcomingDeadline {
  type: WorkItemType;
  id: string;
  title: string;
  /** `AAAA-MM-JJ`. */
  deadline: string;
  /** Jours restants, négatif en cas de retard. */
  days: number;
}

/** Décompte des éléments d'un type (`GET /work-items/stats`). */
export interface WorkItemStats {
  type: WorkItemType;
  total: number;
  /** Éléments non clos. */
  open: number;
  /** Nombre par code de statut, chaque statut du type présent. */
  byStatus: Record<string, number>;
}

/** Vues transverses aux tâches, projets et candidatures. */
export const workItemsApi = {
  /** Étiquettes des tâches et projets, des plus fréquentes aux plus rares. */
  tags: () => http.get<TagCount[]>('/work-items/tags'),

  /**
   * « Deadlines du mois » : éléments non clos à échéance dans les 31 jours,
   * retards en tête. Filtrage et tri sont faits par le serveur.
   *
   * @param today - Date du jour de l'utilisateur (`AAAA-MM-JJ`), l'échéance
   *   étant une date sans heure.
   */
  /** Indicateurs de la vue d'ensemble, calculés par le serveur. */
  stats: () => http.get<WorkItemStats[]>('/work-items/stats'),

  /** Range les cartes d'une colonne de kanban, de haut en bas. */
  reorder: (type: WorkItemType, ids: string[]) =>
    http.put<undefined>('/work-items/order', { type, ids }),

  deadlines: (today: string) =>
    http.get<UpcomingDeadline[]>('/work-items/deadlines', { query: { today } }),
};
