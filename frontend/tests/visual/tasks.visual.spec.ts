import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';
import { expect, test } from '@playwright/test';
import { installFakeTasksApi } from '../e2e/fakeTasksApi';
import { signIn } from '../e2e/session';
import { createdAtOf, isoDateIn, SAMPLE_TASKS } from '../support/sampleTasks';
import { legacyExtensionAvailable, openLegacy } from './legacyExtension';

test.use({ viewport: { width: 1440, height: 900 } });

test.describe('comparaison visuelle avec Homebase', () => {
  test.skip(
    !legacyExtensionAvailable(),
    "Build de l'ancienne extension absent (legacy/homebase-svelte/.output).",
  );

  test('la page Tâches est identique à l’existant', async ({ browser, page }, testInfo) => {
    // Given : l'ancienne extension avec le même jeu de tâches.
    const legacy = await browser.newPage({ locale: 'fr-FR' });
    const legacyTasks = SAMPLE_TASKS.map((task, index) => ({
      id: `task-${String(index)}`,
      text: task.title,
      status: task.status.toLowerCase(),
      prio: task.priority,
      created: createdAtOf(index),
      deadline: task.deadlineInDays === null ? null : isoDateIn(task.deadlineInDays),
    }));
    await openLegacy(
      legacy,
      { hb_tasks_n: 1, hb_tasks_0: legacyTasks, hb_projects_n: 1, hb_projects_0: [] },
      '#/taches',
    );
    await expect(legacy.locator('.task')).toHaveCount(SAMPLE_TASKS.length);
    await legacy.mouse.move(0, 0);
    const reference = await legacy.locator('main').screenshot({ animations: 'disabled' });
    await legacy.close();

    const snapshot = testInfo.snapshotPath('tasks-page.png');
    mkdirSync(dirname(snapshot), { recursive: true });
    writeFileSync(snapshot, reference);

    // When : Scope avec les mêmes données.
    await signIn(page);
    await installFakeTasksApi(page);
    await page.goto('/#/tasks');
    await expect(page.locator('.task')).toHaveCount(SAMPLE_TASKS.length);
    await page.mouse.move(0, 0);

    // Then : la zone de contenu correspond au pixel près (antialiasing toléré).
    expect(await page.locator('main').screenshot({ animations: 'disabled' })).toMatchSnapshot(
      'tasks-page.png',
      { maxDiffPixelRatio: 0.005 },
    );
  });
});
