import { http } from './httpClient';

/** Module que l'utilisateur peut masquer. */
export type ModuleId =
  'WEATHER' | 'CALENDAR' | 'TASKS' | 'PROJECTS' | 'JOB_SEARCH' | 'GARAGE' | 'ENERGY' | 'SHORTCUTS';

export interface ModuleState {
  id: ModuleId;
  enabled: boolean;
}

/** Modules activés de l'utilisateur. Désactiver un module ne supprime aucune donnée. */
export const modulesApi = {
  list: () => http.get<ModuleState[]>('/modules'),
  setEnabled: (id: ModuleId, enabled: boolean) =>
    http.put<ModuleState[]>(`/modules/${id}`, { enabled }),
};
