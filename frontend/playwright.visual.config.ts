import { defineConfig } from '@playwright/test';

/**
 * Comparaison visuelle avec l'application existante (cahier des charges : design
 * identique). Lancée à la main avec `npm run test:visual`, pas en CI : elle a
 * besoin du build de l'ancienne extension (`legacy/homebase-svelte/.output`),
 * qui n'est pas versionné.
 */
export default defineConfig({
  testDir: './tests/visual',
  reporter: 'list',
  snapshotPathTemplate: '{testDir}/__screenshots__/{arg}{ext}',
  use: { baseURL: 'http://localhost:4173', locale: 'fr-FR' },
  webServer: {
    command: 'npm run build:web && npm run preview -- --port 4173 --strictPort',
    url: 'http://localhost:4173',
    reuseExistingServer: true,
    timeout: 120_000,
  },
});
