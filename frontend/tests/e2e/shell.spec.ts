import { expect, test } from '@playwright/test';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

test.describe("coque de l'application", () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
  });

  test('affiche la barre latérale Scope et navigue entre les pages', async ({ page }) => {
    await page.goto('/');

    await expect(page.locator('.sidebar__brand').getByRole('img', { name: 'Scope' })).toBeVisible();
    await page.getByRole('link', { name: 'Tâches' }).click();

    await expect(page).toHaveURL(/#\/tasks$/);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Tâches');
    await expect(page.getByRole('link', { name: 'Tâches' })).toHaveClass(/nav__item--active/);
  });

  test('affiche une silhouette de chargement tant que les données arrivent', async ({ page }) => {
    let release: () => void = () => undefined;
    const pending = new Promise<void>((resolve) => {
      release = resolve;
    });
    await page.route('**/api/v1/tasks', async (route) => {
      await pending;
      await route.fallback();
    });

    await page.goto('/#/tasks');

    await expect(page.locator('.page-skeleton')).toBeVisible();
    release();
    await expect(page.locator('.page-skeleton')).toHaveCount(0);
    await expect(page.locator('.board')).toBeVisible();
  });

  test('redirige les anciens liens Homebase', async ({ page }) => {
    await page.goto('/#/emploi');

    await expect(page).toHaveURL(/#\/job-search$/);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText("Recherche d'emploi");
  });

  test('replie la barre avec la touche B et mémorise le choix', async ({ page }) => {
    await page.goto('/');
    const sidebar = page.locator('.sidebar');
    // L'application est montée après la vérification de la session.
    await expect(sidebar).toBeVisible();

    await page.keyboard.press('b');
    await expect(sidebar).toHaveClass(/sidebar--collapsed/);
    await expect(sidebar).toHaveCSS('width', '68px');

    await page.reload();
    await expect(sidebar).toHaveClass(/sidebar--collapsed/);
  });

  test('recharge les données quand l’onglet redevient visible', async ({ page }) => {
    await page.goto('/#/tasks');
    await expect(page.locator('.task').first()).toBeVisible();

    const reload = page.waitForRequest((request) => request.url().endsWith('/api/v1/tasks'));
    await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')));

    await reload;
  });
});
