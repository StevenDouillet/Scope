import { expect, test } from '@playwright/test';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

test.describe('page Raccourcis', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
    await page.goto('/#/shortcuts');
  });

  test('affiche les tuiles numérotées avec l’initiale si l’icône manque', async ({ page }) => {
    await expect(page.getByText('8 raccourcis · glisser-déposer en mode Modifier')).toBeVisible();
    const first = page.locator('.tile').first();
    await expect(first).toHaveAttribute('href', 'https://mail.google.com');
    await expect(first.locator('.tile__index')).toHaveText('01');
    await expect(first.locator('.tile__avatar')).toHaveText('G');
  });

  test('ajoute un raccourci', async ({ page }) => {
    await page.getByRole('button', { name: '＋ Ajouter un raccourci' }).click();
    await page.getByPlaceholder('Nom').fill('Le Monde');
    await page.getByPlaceholder('https://…').fill('lemonde.fr');
    await page.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(page.getByRole('status')).toHaveText('Raccourci « Le Monde » ajouté');
    await expect(page.locator('.tile').last()).toHaveAttribute('href', 'https://lemonde.fr');
  });

  test('réordonne et supprime en mode Modifier', async ({ page }) => {
    await page.getByRole('button', { name: 'Modifier' }).click();
    await page.locator('.tile', { hasText: 'Maps' }).dragTo(page.locator('.tile').first());
    await expect(page.locator('.tile h3').first()).toHaveText('Maps');

    await page.getByRole('button', { name: 'Supprimer Netflix' }).click();
    await expect(page.locator('.tile', { hasText: 'Netflix' })).toHaveCount(0);

    await page.getByRole('button', { name: 'Terminé' }).click();
    await expect(page.locator('.tile__index').first()).toHaveText('01');
  });
});
