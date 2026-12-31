import type { RouteRecordRaw } from 'vue-router';
import type { IconName } from '@/components/ui/icons';
import type { MessageKey } from '@/i18n';
import type { ModuleId } from '@/services/api/modulesApi';

/** Métadonnées d'affichage d'une page dans le menu latéral. */
export interface PageMeta {
  /** Clé du libellé affiché dans le menu. */
  label: MessageKey;
  /** Libellé court de la barre d'onglets mobile, quand `label` y est trop long. */
  shortLabel?: MessageKey;
  /** Icône, seule visible en mode replié. */
  icon: IconName;
}

declare module 'vue-router' {
  interface RouteMeta {
    /** Module de la page : désactivé, il la retire du menu et renvoie vers la vue d'ensemble. */
    module?: ModuleId;
    /** Entrée du menu latéral ; absente pour les pages hors navigation. */
    page?: PageMeta;
    /** Page accessible sans être connecté (connexion, inscription, liens reçus par e-mail). */
    public?: boolean;
    /** Page réservée aux visiteurs non connectés : une session ouverte renvoie vers l'application. */
    guestOnly?: boolean;
    /** Page des comptes par e-mail : renvoie vers la connexion quand ils sont fermés (réglage en base). */
    passwordAccounts?: boolean;
  }
}

/**
 * Pages de l'application, dans l'ordre du menu.
 *
 * Un chemin inconnu ramène à la vue d'ensemble.
 */
export const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/features/auth/LoginPage.vue'),
    meta: { public: true, guestOnly: true },
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/features/auth/RegisterPage.vue'),
    meta: { public: true, passwordAccounts: true, guestOnly: true },
  },
  {
    path: '/forgot-password',
    name: 'forgot-password',
    component: () => import('@/features/auth/ForgotPasswordPage.vue'),
    meta: { public: true, passwordAccounts: true, guestOnly: true },
  },
  {
    // Liens reçus par e-mail : ils ouvrent une nouvelle session, même si une autre est ouverte.
    path: '/reset-password',
    name: 'reset-password',
    component: () => import('@/features/auth/ResetPasswordPage.vue'),
    meta: { public: true, passwordAccounts: true },
  },
  {
    path: '/verify-email',
    name: 'verify-email',
    component: () => import('@/features/auth/VerifyEmailPage.vue'),
    meta: { public: true, passwordAccounts: true },
  },
  {
    path: '/',
    name: 'overview',
    component: () => import('@/features/dashboard/OverviewPage.vue'),
    meta: { page: { label: 'nav.overview', shortLabel: 'nav.overviewShort', icon: 'overview' } },
  },
  {
    path: '/weather',
    name: 'weather',
    component: () => import('@/features/weather/WeatherPage.vue'),
    meta: { module: 'WEATHER', page: { label: 'nav.weather', icon: 'weather' } },
  },
  {
    path: '/calendar',
    name: 'calendar',
    component: () => import('@/features/calendar/CalendarPage.vue'),
    meta: {
      module: 'CALENDAR',
      page: { label: 'nav.calendar', shortLabel: 'nav.calendarShort', icon: 'calendar' },
    },
  },
  {
    path: '/tasks',
    name: 'tasks',
    component: () => import('@/features/tasks/TasksPage.vue'),
    meta: { module: 'TASKS', page: { label: 'nav.tasks', icon: 'tasks' } },
  },
  {
    path: '/projects',
    name: 'projects',
    component: () => import('@/features/projects/ProjectsPage.vue'),
    meta: { module: 'PROJECTS', page: { label: 'nav.projects', icon: 'projects' } },
  },
  {
    // Kanban d'un projet, ouvert depuis la page Projets.
    path: '/projects/:id',
    name: 'project',
    component: () => import('@/features/projects/ProjectPage.vue'),
    meta: { module: 'PROJECTS' },
  },
  {
    path: '/job-search',
    name: 'job-search',
    component: () => import('@/features/jobsearch/JobSearchPage.vue'),
    meta: { module: 'JOB_SEARCH', page: { label: 'nav.jobs', icon: 'jobs' } },
  },
  {
    path: '/garage',
    name: 'garage',
    component: () => import('@/features/garage/GaragePage.vue'),
    meta: {
      module: 'GARAGE',
      page: { label: 'nav.garage', shortLabel: 'nav.garageShort', icon: 'garage' },
    },
  },
  {
    // Fiche d'un véhicule, ouverte depuis la page Mon Garage.
    path: '/garage/:id',
    name: 'vehicle',
    component: () => import('@/features/garage/VehiclePage.vue'),
    meta: { module: 'GARAGE' },
  },
  {
    path: '/energy',
    name: 'energy',
    component: () => import('@/features/energy/EnergyPage.vue'),
    meta: { module: 'ENERGY', page: { label: 'nav.energy', icon: 'energy' } },
  },
  {
    path: '/shortcuts',
    name: 'shortcuts',
    component: () => import('@/features/shortcuts/ShortcutsPage.vue'),
    meta: {
      module: 'SHORTCUTS',
      page: { label: 'nav.shortcuts', shortLabel: 'nav.shortcutsShort', icon: 'shortcuts' },
    },
  },
  {
    // Hors du menu « Espace » : lien dédié en bas de la barre latérale.
    path: '/settings',
    name: 'settings',
    component: () => import('@/features/settings/SettingsPage.vue'),
  },
  { path: '/:pathMatch(.*)*', redirect: '/' },
];

/** Entrée du menu latéral, dérivée des routes portant des métadonnées de page. */
export interface NavigationItem extends PageMeta {
  name: string;
  path: string;
  /** Module qui fournit la page ; absent, elle est toujours accessible. */
  module?: ModuleId;
}

export const navigationItems: NavigationItem[] = routes.flatMap((route) =>
  route.meta?.page && typeof route.name === 'string'
    ? [{ name: route.name, path: route.path, module: route.meta.module, ...route.meta.page }]
    : [],
);
