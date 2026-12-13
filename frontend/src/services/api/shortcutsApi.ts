import { http } from './httpClient';

/** Raccourci vers un site. */
export interface Shortcut {
  id: string;
  name: string;
  url: string;
}

/** Appels HTTP des raccourcis (page Raccourcis, bandeau, Alt+1…9). */
export const shortcutsApi = {
  /** Raccourcis dans l'ordre choisi. */
  list: () => http.get<Shortcut[]>('/shortcuts'),

  /** Ajoute en fin de liste ; l'adresse est complétée en `https://` par le serveur. */
  create: (name: string, url: string) => http.post<Shortcut>('/shortcuts', { name, url }),

  reorder: (ids: string[]) => http.put<Shortcut[]>('/shortcuts/order', { ids }),

  remove: (id: string) => http.delete<undefined>(`/shortcuts/${id}`),
};
