import type { RouteRecordRaw } from 'vue-router';

/** Métadonnées d'affichage d'une page dans le menu latéral. */
export interface PageMeta {
  /** Libellé affiché dans le menu (identique à l'application existante). */
  label: string;
  /** Glyphe Unicode servant d'icône, y compris en mode replié. */
  glyph: string;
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
    meta: { page: { label: "Vue d'ensemble", glyph: '▦' } },
  },
  {
    path: '/weather',
    name: 'weather',
    component: () => import('@/features/weather/WeatherPage.vue'),
    meta: { page: { label: 'Météo', glyph: '◐' } },
  },
  {
    path: '/tasks',
    name: 'tasks',
    component: () => import('@/features/tasks/TasksPage.vue'),
    meta: { page: { label: 'Tâches', glyph: '✓' } },
  },
  {
    path: '/projects',
    name: 'projects',
    component: () => import('@/features/projects/ProjectsPage.vue'),
    meta: { page: { label: 'Projets', glyph: '◆' } },
  },
  {
    path: '/job-search',
    name: 'job-search',
    component: () => import('@/features/jobsearch/JobSearchPage.vue'),
    meta: { page: { label: 'Emploi', glyph: '◎' } },
  },
  {
    path: '/shortcuts',
    name: 'shortcuts',
    component: () => import('@/features/shortcuts/ShortcutsPage.vue'),
    meta: { page: { label: 'Raccourcis', glyph: '◇' } },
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
