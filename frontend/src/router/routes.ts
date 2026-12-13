import type { RouteRecordRaw } from 'vue-router';
import type { IconName } from '@/components/ui/icons';
import type { MessageKey } from '@/i18n';

/** Métadonnées d'affichage d'une page dans le menu latéral. */
export interface PageMeta {
  /** Clé du libellé affiché dans le menu. */
  label: MessageKey;
  /** Icône, seule visible en mode replié. */
  icon: IconName;
}

declare module 'vue-router' {
  interface RouteMeta {
    /** Entrée du menu latéral ; absente pour les pages hors navigation. */
    page?: PageMeta;
    /** Page accessible sans être connecté (seulement `/login`). */
    public?: boolean;
  }
}

/**
 * Pages de l'application, dans l'ordre du menu.
 *
 * Les chemins sont en anglais (convention de nommage) ; les anciens chemins
 * français de l'extension Homebase (`#/meteo`, `#/taches`…) sont redirigés
 * pour ne pas casser les favoris existants.
 */
export const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/features/auth/LoginPage.vue'),
    meta: { public: true },
  },
  {
    path: '/',
    name: 'overview',
    component: () => import('@/features/dashboard/OverviewPage.vue'),
    meta: { page: { label: 'nav.overview', icon: 'overview' } },
  },
  {
    path: '/weather',
    name: 'weather',
    component: () => import('@/features/weather/WeatherPage.vue'),
    meta: { page: { label: 'nav.weather', icon: 'weather' } },
  },
  {
    path: '/tasks',
    name: 'tasks',
    component: () => import('@/features/tasks/TasksPage.vue'),
    meta: { page: { label: 'nav.tasks', icon: 'tasks' } },
  },
  {
    path: '/projects',
    name: 'projects',
    component: () => import('@/features/projects/ProjectsPage.vue'),
    meta: { page: { label: 'nav.projects', icon: 'projects' } },
  },
  {
    path: '/job-search',
    name: 'job-search',
    component: () => import('@/features/jobsearch/JobSearchPage.vue'),
    meta: { page: { label: 'nav.jobs', icon: 'jobs' } },
  },
  {
    path: '/shortcuts',
    name: 'shortcuts',
    component: () => import('@/features/shortcuts/ShortcutsPage.vue'),
    meta: { page: { label: 'nav.shortcuts', icon: 'shortcuts' } },
  },
  {
    // Hors du menu « Espace » : lien dédié en bas de la barre latérale.
    path: '/settings',
    name: 'settings',
    component: () => import('@/features/settings/SettingsPage.vue'),
  },
  { path: '/meteo', redirect: '/weather' },
  { path: '/taches', redirect: '/tasks' },
  { path: '/projets', redirect: '/projects' },
  { path: '/emploi', redirect: '/job-search' },
  { path: '/raccourcis', redirect: '/shortcuts' },
  { path: '/:pathMatch(.*)*', redirect: '/' },
];

/** Entrée du menu latéral, dérivée des routes portant des métadonnées de page. */
export interface NavigationItem extends PageMeta {
  name: string;
  path: string;
}

export const navigationItems: NavigationItem[] = routes.flatMap((route) =>
  route.meta?.page && typeof route.name === 'string'
    ? [{ name: route.name, path: route.path, ...route.meta.page }]
    : [],
);
