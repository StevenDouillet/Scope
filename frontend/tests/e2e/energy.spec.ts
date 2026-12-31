import { expect, test } from '@playwright/test';
import { installEnergyApi } from './energyApi';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

test.describe('énergie', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
  });

  test('relie un compteur, en gardant la saisie si le jeton est refusé', async ({ page }) => {
    await installEnergyApi(page, false);
    await page.goto('/#/energy');

    await page.getByRole('button', { name: 'Relier mon compteur' }).click();
    const dialog = page.getByRole('dialog');
    await dialog.getByLabel('Jeton').fill('refused');
    await dialog.getByRole('button', { name: 'Enregistrer' }).click();
    await expect(dialog.getByRole('alert')).toHaveText('Ce jeton a expiré.');
    await expect(dialog.getByLabel('Jeton')).toHaveValue('refused');

    await dialog.getByLabel('Jeton').fill('ok');
    await dialog.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(dialog).toHaveCount(0);
    await expect(page.locator('.metrics')).toContainText('18,4 kWh');
    await expect(page.locator('.chart').first().locator('.chart__slot')).toHaveCount(2);
  });

  test('parcourt les jours connus, sans dépasser le dernier', async ({ page }) => {
    await installEnergyApi(page);
    await page.goto('/#/energy');

    await page.getByRole('tab', { name: 'Jour' }).click();
    await expect(page.locator('.chart__slot')).toHaveCount(48);
    const next = page.getByRole('button', { name: 'Période suivante' });
    const previous = page.getByRole('button', { name: 'Période précédente' });
    await expect(next).toBeDisabled();
    await previous.click();
    await expect(previous).toBeDisabled();
    await expect(next).toBeEnabled();
  });

  test('montre ce qui consomme et ouvre le jour d’un pic', async ({ page }) => {
    await installEnergyApi(page);
    await page.goto('/#/energy');

    const usage = page.locator('.card', { hasText: 'Ce qui consomme' });
    await expect(usage).toContainText('Gros appareils');
    await expect(usage).toContainText('23:00 → 01:00');
    await expect(page.locator('.card', { hasText: 'En bref' })).toContainText('285 kWh · 74 €');

    await page.getByRole('button', { name: /12:00 → 13:00/ }).click();
    await expect(page.getByRole('tab', { name: 'Jour' })).toHaveAttribute('aria-selected', 'true');
    await expect(page.getByRole('button', { name: 'Période précédente' })).toBeDisabled();
  });

  test('ajoute un tarif en heures creuses et affiche le coût', async ({ page }) => {
    await installEnergyApi(page);
    await page.goto('/#/energy');

    await page.getByRole('button', { name: 'Ajouter mon tarif' }).click();
    const dialog = page.getByRole('dialog');
    await dialog.getByRole('tab', { name: 'Heures creuses' }).click();
    await dialog.getByLabel('Prix du kWh plein').fill('0.2146');
    await dialog.getByLabel('Prix du kWh creux').fill('0.1696');
    await dialog.getByLabel('Abonnement par mois').fill('15.74');
    await dialog.getByRole('button', { name: 'Ajouter une plage' }).click();
    await dialog.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(page.locator('.metrics')).toContainText('4,74 €');
    await page.getByRole('button', { name: 'Tarif', exact: true }).click();
    await expect(dialog.getByLabel('Début')).toHaveCount(2);
    await expect(dialog.getByLabel('Prix du kWh creux')).toHaveValue('0.1696');
  });

  test('résume la consommation sur la vue d’ensemble', async ({ page }) => {
    await installEnergyApi(page);
    await page.goto('/');

    const card = page.locator('.card', { hasText: 'Énergie' });
    await expect(card).toContainText('9,2 kWh');
    await card.getByRole('button', { name: /Voir la page/ }).click();
    await expect(page).toHaveURL(/#\/energy$/);
  });
});
