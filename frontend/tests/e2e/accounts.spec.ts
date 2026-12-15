import { expect, test } from '@playwright/test';
import { GOOD_PASSWORD, installAccountApi } from './accounts';
import { installFakeApi } from './fakeApi';

test.describe('comptes par e-mail', () => {
  test('crée un compte puis invite à ouvrir le lien reçu', async ({ page }) => {
    const requests = await installAccountApi(page);
    await page.goto('/#/login');

    await page.getByRole('link', { name: "S'inscrire" }).click();
    // La page se charge à la demande : attendre qu'elle remplace la connexion avant de saisir.
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Créer un compte');
    await page.getByLabel('Adresse e-mail').fill('nouveau@example.com');
    await page.getByLabel('Mot de passe', { exact: true }).fill(GOOD_PASSWORD);
    await page.getByRole('button', { name: 'Créer mon compte' }).click();

    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Vérifie ta boîte mail');
    await expect(page.getByText('nouveau@example.com')).toBeVisible();
    expect(requests.register).toEqual([
      { email: 'nouveau@example.com', password: GOOD_PASSWORD, language: 'fr' },
    ]);
  });

  test('se connecte avec un e-mail et un mot de passe', async ({ page }) => {
    await installAccountApi(page);
    await installFakeApi(page);
    await page.goto('/#/tasks');

    await page.getByLabel('Adresse e-mail').fill('steven@example.com');
    await page.getByLabel('Mot de passe', { exact: true }).fill(GOOD_PASSWORD);
    await page.getByRole('button', { name: 'Se connecter', exact: true }).click();

    await expect(page).toHaveURL(/#\/tasks$/);
    await expect(page.locator('.sidebar')).toBeVisible();
  });

  test('ne garde pas la session si « Se souvenir de moi » est décoché', async ({ page }) => {
    await installAccountApi(page);
    await installFakeApi(page);
    await page.goto('/#/login');

    await page.getByLabel('Adresse e-mail').fill('steven@example.com');
    await page.getByLabel('Mot de passe', { exact: true }).fill(GOOD_PASSWORD);
    await page.getByLabel('Se souvenir de moi').uncheck();
    await page.getByRole('button', { name: 'Se connecter', exact: true }).click();
    await expect(page.locator('.sidebar')).toBeVisible();

    const stored = await page.evaluate(() => ({
      local: localStorage.getItem('scope.refresh-token'),
      session: sessionStorage.getItem('scope.refresh-token'),
    }));
    expect(stored).toEqual({ local: null, session: 'refresh-e2e' });
  });

  test('signale un mot de passe incorrect', async ({ page }) => {
    await installAccountApi(page);
    await page.goto('/#/login');

    await page.getByLabel('Adresse e-mail').fill('steven@example.com');
    await page.getByLabel('Mot de passe', { exact: true }).fill('mauvais mot de passe');
    await page.getByRole('button', { name: 'Se connecter', exact: true }).click();

    await expect(page.getByRole('alert')).toHaveText('E-mail ou mot de passe incorrect.');
  });

  test('renvoie le lien de confirmation depuis la connexion', async ({ page }) => {
    const requests = await installAccountApi(page);
    await page.goto('/#/login');

    await page.getByLabel('Adresse e-mail').fill('pas-confirme@example.com');
    await page.getByLabel('Mot de passe', { exact: true }).fill(GOOD_PASSWORD);
    await page.getByRole('button', { name: 'Se connecter', exact: true }).click();
    await page.getByRole('button', { name: 'Renvoyer le lien' }).click();

    await expect(page.getByRole('status')).toContainText('un nouveau lien vient de partir');
    expect(requests.resend).toEqual([{ email: 'pas-confirme@example.com' }]);
  });

  test('demande un lien de réinitialisation avec l’adresse déjà saisie', async ({ page }) => {
    const requests = await installAccountApi(page);
    await page.goto('/#/login');

    await page.getByLabel('Adresse e-mail').fill('steven@example.com');
    await page.getByRole('link', { name: 'Mot de passe oublié ?' }).click();
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Mot de passe oublié');
    await expect(page.getByLabel('Adresse e-mail')).toHaveValue('steven@example.com');
    await page.getByRole('button', { name: 'Envoyer le lien' }).click();

    await expect(page.getByText('Si un compte existe pour steven@example.com')).toBeVisible();
    expect(requests.forgot).toEqual([{ email: 'steven@example.com' }]);
  });

  test('choisit un nouveau mot de passe depuis le lien reçu', async ({ page }) => {
    const requests = await installAccountApi(page);
    await installFakeApi(page);
    await page.goto('/#/reset-password?token=valide');

    await page
      .getByRole('textbox', { name: 'Nouveau mot de passe' })
      .fill('mon nouveau mot de passe');
    await page.getByRole('button', { name: 'Enregistrer et me connecter' }).click();

    await expect(page.locator('.sidebar')).toBeVisible();
    await expect(page).toHaveURL(/#\/$/);
    expect(requests.reset).toEqual([{ token: 'valide', password: 'mon nouveau mot de passe' }]);
  });

  test('confirme l’adresse depuis le lien reçu et ouvre la session', async ({ page }) => {
    await installAccountApi(page);
    await installFakeApi(page);

    await page.goto('/#/verify-email?token=valide');

    await expect(page.locator('.sidebar')).toBeVisible();
    await expect(page.getByRole('heading', { level: 1 })).toContainText('Steven');
  });

  test('propose un nouveau lien quand le lien de confirmation a expiré', async ({ page }) => {
    const requests = await installAccountApi(page);

    await page.goto('/#/verify-email?token=perime');
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Lien expiré');
    await page.getByLabel('Adresse e-mail').fill('steven@example.com');
    await page.getByRole('button', { name: 'Renvoyer le lien' }).click();

    await expect(page.getByRole('status')).toBeVisible();
    expect(requests.resend).toEqual([{ email: 'steven@example.com' }]);
  });

  test('ne propose que Google quand les comptes par e-mail sont fermés', async ({ page }) => {
    await installAccountApi(page);
    await page.route('**/api/v1/auth/options', (route) =>
      route.fulfill({ json: { google: true, password: false } }),
    );

    await page.goto('/#/register');

    await expect(page).toHaveURL(/#\/login$/);
    await expect(page.getByRole('button', { name: 'Se connecter avec Google' })).toBeVisible();
    await expect(page.getByLabel('Adresse e-mail')).toHaveCount(0);
    await expect(page.getByRole('link', { name: "S'inscrire" })).toHaveCount(0);
  });
});
