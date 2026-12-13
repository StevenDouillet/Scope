import { expect, test } from '@playwright/test';
import { installFakeTasksApi } from './fakeTasksApi';
import { signIn } from './session';

test.describe("coque de l'application", () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeTasksApi(page);
  });

  test('affiche la barre latérale Scope et navigue entre les pages', async ({ page }) => {
    await page.goto('/');

    await expect(page.locator('.sidebar__brand')).toContainText('Scope');
    await page.getByRole('link', { name: 'Tâches' }).click();

    await expect(page).toHaveURL(/#\/tasks$/);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Tâches');
    await expect(page.getByRole('link', { name: 'Tâches' })).toHaveClass(/nav__item--active/);
  });

  test('redirige les anciens liens Homebase', async ({ page }) => {
    await page.goto('/#/emploi');

    await expect(page).toHaveURL(/#\/job-search$/);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText("Recherche d'emploi");
  });

  test('replie la barre avec la touche B et mémorise le choix', async ({ page }) => {
    await page.goto('/');
    const sidebar = page.locator('.sidebar');

    await page.keyboard.press('b');
    await expect(sidebar).toHaveClass(/sidebar--collapsed/);
    await expect(sidebar).toHaveCSS('width', '68px');

    await page.reload();
    await expect(sidebar).toHaveClass(/sidebar--collapsed/);
  });
});
