import { expect, test } from '@playwright/test';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

test.describe('réglages', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
  });

  test('sans nom, la vue d’ensemble ne salue que par la formule', async ({ page }) => {
    await page.goto('/#/settings');

    await page.getByPlaceholder('Facultatif').fill('');
    await page.getByRole('button', { name: 'Enregistrer' }).click();
    await expect(
      page.getByRole('status').filter({ hasText: 'Réglages enregistrés' }),
    ).toBeVisible();

    await page.locator('.sidebar__brand').click();
    await expect(page).toHaveURL(/#\/$/);
    await expect(page.getByRole('heading', { level: 1 })).not.toContainText('Steven');
  });

  test('passe l’interface en anglais et garde le choix sur le compte', async ({ page }) => {
    await page.goto('/#/settings');

    await page.getByRole('tab', { name: 'English' }).click();
    await page.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Settings');
    await expect(page.getByRole('link', { name: 'Tasks' })).toBeVisible();

    await page.reload();
    await expect(page.getByRole('link', { name: 'Tasks' })).toBeVisible();
  });
});
