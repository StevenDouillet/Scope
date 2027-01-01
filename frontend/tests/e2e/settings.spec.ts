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
    await expect(
      page.getByRole('status').filter({ hasText: 'Réglages enregistrés' }),
    ).toBeVisible();

    await page.locator('.sidebar__brand').click();
    await expect(page).toHaveURL(/#\/$/);
    await expect(page.getByRole('heading', { level: 1 })).not.toContainText('Steven');
  });

  test('change de thème et le garde dès l’ouverture suivante', async ({ page }) => {
    await page.goto('/#/settings');
    const root = page.locator('html');
    await expect(root).toHaveAttribute('data-theme', 'midnight');

    await page.getByText('Jardin pastel').click();
    await expect(root).toHaveAttribute('data-theme', 'garden');
    await expect(page.locator('meta[name="theme-color"]')).toHaveAttribute('content', '#f8f1e7');

    await page.reload();
    await expect(root).toHaveAttribute('data-theme', 'garden');
    await expect(page.getByRole('radio', { name: /Jardin pastel/ })).toBeChecked();
  });

  test('personnalise un thème, l’essaie en direct et le garde', async ({ page }) => {
    await page.goto('/#/settings');
    const root = page.locator('html');
    const variable = (name: string) =>
      root.evaluate((el, key) => getComputedStyle(el).getPropertyValue(key).trim(), name);

    // Annuler ne garde rien.
    await page.getByRole('button', { name: 'Personnaliser' }).click();
    await page.getByLabel('Boutons et liens').fill('#ff8a65');
    await expect.poll(() => variable('--color-primary')).toBe('#ff8a65');
    await page.getByRole('button', { name: 'Annuler' }).click();
    expect(await variable('--color-primary')).toBe('#a58bff');

    // Enregistrer garde les retouches, dès le premier affichage de la visite suivante.
    await page.getByRole('button', { name: 'Personnaliser' }).click();
    await page.getByLabel('Boutons et liens').fill('#ff8a65');
    await page.getByLabel('Titres').selectOption('Lora');
    await page.getByRole('tab', { name: 'Droits' }).click();
    await page.getByRole('button', { name: 'Enregistrer' }).click();
    await expect(page.getByRole('button', { name: 'Personnaliser' })).toBeVisible();
    await page.reload();
    expect(await variable('--color-primary')).toBe('#ff8a65');
    expect(await variable('--radius-lg')).toBe('6px');
    await expect(page.getByRole('heading', { level: 1 })).toHaveCSS('font-family', /Lora/);
  });

  test('passe l’interface en anglais et garde le choix sur le compte', async ({ page }) => {
    await page.goto('/#/settings');

    await page.getByRole('tab', { name: 'English' }).click();

    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Settings');
    await expect(page.getByRole('link', { name: 'Tasks' })).toBeVisible();

    await page.reload();
    await expect(page.getByRole('link', { name: 'Tasks' })).toBeVisible();
  });
});
