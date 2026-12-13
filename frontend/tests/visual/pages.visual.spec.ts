import { test } from '@playwright/test';
import { SAMPLE_FORECAST, SAMPLE_PLACE } from '../support/sampleForecast';
import { SAMPLE_JOBS } from '../support/sampleJobs';
import { SAMPLE_SHORTCUTS } from '../support/sampleShortcuts';
import { SAMPLE_PROJECTS } from '../support/sampleProjects';
import { SAMPLE_TASKS } from '../support/sampleTasks';
import { compareWithLegacy } from './compare';
import { legacyExtensionAvailable } from './legacyExtension';

/** Même relevé météo, récent, des deux côtés : aucun appel réseau. */
function weatherCache() {
  const place = { ...SAMPLE_PLACE };
  return [
    {
      legacyKey: 'hb_weather',
      scopeKey: 'scope.weather',
      value: { t: Date.now(), place, forecast: SAMPLE_FORECAST },
    },
    { legacyKey: 'hb_place', scopeKey: 'scope.place', value: place },
  ];
}

test.use({ viewport: { width: 1440, height: 900 } });

test.describe('comparaison visuelle avec Homebase', () => {
  test.skip(
    !legacyExtensionAvailable(),
    "Build de l'ancienne extension absent (legacy/homebase-svelte/.output).",
  );

  test('la page Tâches est identique à l’existant', async ({ browser, page }, testInfo) => {
    await compareWithLegacy(browser, page, testInfo, {
      name: 'tasks-page',
      legacyHash: '#/taches',
      scopePath: '/#/tasks',
      ready: { selector: '.task', count: SAMPLE_TASKS.length },
    });
  });

  test('la page Projets est identique à l’existant', async ({ browser, page }, testInfo) => {
    await compareWithLegacy(browser, page, testInfo, {
      name: 'projects-page',
      legacyHash: '#/projets',
      scopePath: '/#/projects',
      ready: { selector: '.project', count: SAMPLE_PROJECTS.length },
    });
  });

  test('la page Emploi est identique à l’existant', async ({ browser, page }, testInfo) => {
    await compareWithLegacy(browser, page, testInfo, {
      name: 'job-search-page',
      legacyHash: '#/emploi',
      scopePath: '/#/job-search',
      ready: { selector: '.job', count: SAMPLE_JOBS.length },
    });
  });

  test('la page Raccourcis est identique à l’existant', async ({ browser, page }, testInfo) => {
    await compareWithLegacy(browser, page, testInfo, {
      name: 'shortcuts-page',
      legacyHash: '#/raccourcis',
      // Sous-titre « Alt + 1…9 » retiré à la demande de l'utilisateur (E-07).
      legacyStyle: '.sub { display: none !important; }',
      scopePath: '/#/shortcuts',
      ready: { selector: '.tile__avatar, .avatar', count: SAMPLE_SHORTCUTS.length },
    });
  });

  test('la page Météo est identique à l’existant', async ({ browser, page }, testInfo) => {
    await compareWithLegacy(browser, page, testInfo, {
      name: 'weather-page',
      legacyHash: '#/meteo',
      scopePath: '/#/weather',
      ready: { selector: 'svg[aria-label="Température des prochaines 24 heures"]', count: 1 },
      localCache: weatherCache(),
    });
  });

  test('la vue d’ensemble est identique à l’existant', async ({ browser, page }, testInfo) => {
    await compareWithLegacy(browser, page, testInfo, {
      name: 'overview-page',
      legacyHash: '#/',
      scopePath: '/#/',
      ready: { selector: 'svg[aria-label="Température des prochaines 24 heures"]', count: 1 },
      localCache: weatherCache(),
    });
  });
});
