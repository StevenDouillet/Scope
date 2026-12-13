import { expect, test } from '@playwright/test';
import { signIn } from './session';

test.describe('authentification', () => {
  test('affiche la page de connexion sans session', async ({ page }) => {
    await page.goto('/#/tasks');

    await expect(page).toHaveURL(/#\/login\?redirect=\/tasks$/);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Connexion');
    await expect(page.locator('.sidebar')).toHaveCount(0);
  });

  test('restaure la session et salue par le prénom', async ({ page }) => {
    await signIn(page);
    await page.goto('/');

    await expect(page.getByRole('heading', { level: 1 })).toContainText('Steven');
  });

  test('déconnecte et revient à la page de connexion', async ({ page }) => {
    await signIn(page);
    await page.goto('/');

    await page.getByRole('button', { name: 'Se déconnecter' }).click();

    await expect(page).toHaveURL(/#\/login$/);
    expect(await page.evaluate(() => localStorage.getItem('scope.refresh-token'))).toBeNull();
  });
});
