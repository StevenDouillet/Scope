import { expect, test } from '@playwright/test';
import { signIn } from './session';

test.describe('authentification', () => {
  test('affiche la page de connexion sans session', async ({ page }) => {
    await page.goto('/#/tasks');

    await expect(page).toHaveURL(/#\/login\?redirect=\/tasks$/);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Connexion');
    await expect(page.locator('.sidebar')).toHaveCount(0);
  });

  test('n’affiche jamais la barre latérale avant la redirection vers la connexion', async ({
    page,
  }) => {
    // Note chaque apparition de la barre, même furtive, dès le premier rendu.
    await page.addInitScript(() => {
      const seen = { sidebar: false };
      Object.assign(window, { seen });
      new MutationObserver(() => {
        if (document.querySelector('.sidebar')) seen.sidebar = true;
      }).observe(document, { childList: true, subtree: true });
    });
    // Restauration lente : la session reste inconnue un moment.
    await page.addInitScript(() => {
      localStorage.setItem('scope.refresh-token', 'refresh-expire');
    });
    await page.route('**/api/v1/auth/refresh', async (route) => {
      await new Promise((resolve) => setTimeout(resolve, 400));
      await route.fulfill({ status: 401, json: { title: 'Session expirée', status: 401 } });
    });

    await page.goto('/');

    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Connexion');
    expect(
      await page.evaluate(() => (window as unknown as { seen: { sidebar: boolean } }).seen.sidebar),
    ).toBe(false);
  });

  test('prépare la connexion par e-mail sans l’activer', async ({ page }) => {
    await page.goto('/#/login');

    await page.getByRole('button', { name: 'Se connecter', exact: true }).click();

    await expect(page.getByRole('status')).toContainText('arrive bientôt');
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
