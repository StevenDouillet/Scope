import type { TagCount } from '@/features/workitems/tags';
import { http } from './httpClient';

/** Vues transverses aux tâches, projets et candidatures. */
export const workItemsApi = {
  /** Étiquettes des tâches et projets, des plus fréquentes aux plus rares. */
  tags: () => http.get<TagCount[]>('/work-items/tags'),
};
