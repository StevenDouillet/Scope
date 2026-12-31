import type { IconName } from '@/components/ui/icons';
import type { MessageKey } from '@/i18n';
import type { ModuleId } from '@/services/api/modulesApi';

/** Module activable, tel que présenté dans les réglages. */
export interface ModuleDescriptor {
  id: ModuleId;
  label: MessageKey;
  description: MessageKey;
  icon: IconName;
}

/**
 * Seule déclaration des modules côté interface. Pour en ajouter un : l'ajouter ici et dans
 * `AppModule` côté serveur, puis porter son identifiant dans `meta.module` de ses routes.
 * Le menu, l'accès aux pages et les réglages suivent d'eux-mêmes ; la vue d'ensemble
 * affiche ses cartes sous condition de `useModulesStore().isEnabled(...)`.
 */
export const MODULES: readonly ModuleDescriptor[] = [
  { id: 'WEATHER', label: 'nav.weather', description: 'modules.weather', icon: 'weather' },
  { id: 'CALENDAR', label: 'nav.calendar', description: 'modules.calendar', icon: 'calendar' },
  { id: 'TASKS', label: 'nav.tasks', description: 'modules.tasks', icon: 'tasks' },
  { id: 'PROJECTS', label: 'nav.projects', description: 'modules.projects', icon: 'projects' },
  { id: 'JOB_SEARCH', label: 'nav.jobs', description: 'modules.jobs', icon: 'jobs' },
  { id: 'GARAGE', label: 'nav.garage', description: 'modules.garage', icon: 'garage' },
  { id: 'ENERGY', label: 'nav.energy', description: 'modules.energy', icon: 'energy' },
  { id: 'SHORTCUTS', label: 'nav.shortcuts', description: 'modules.shortcuts', icon: 'shortcuts' },
];
