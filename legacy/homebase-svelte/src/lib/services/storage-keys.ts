/** Données du profil (chrome.storage.sync). Ne pas renommer : compatibilité v1. */
export const SYNC_KEYS = {
  settings: 'hb_settings',
  tasks: 'hb_tasks',
  projects: 'hb_projects',
  jobs: 'hb_jobs',
  shortcuts: 'hb_shortcuts',
} as const;

/** Cache propre à la machine (chrome.storage.local). */
export const LOCAL_KEYS = {
  place: 'hb_place',
  weather: 'hb_weather',
} as const;
