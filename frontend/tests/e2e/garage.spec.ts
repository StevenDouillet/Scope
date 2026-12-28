import { expect, test } from '@playwright/test';
import { installFakeApi } from './fakeApi';
import { installGarageApi } from './garageApi';
import { signIn } from './session';

test.describe('garage', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
  });

  test('ajoute une voiture de circuit, sans suivi administratif, et ouvre sa fiche', async ({
    page,
  }) => {
    const requests = await installGarageApi(page);
    await page.goto('/#/garage');
    await expect(page.locator('.tile')).toHaveCount(1);
    await expect(page.getByRole('main').getByText(/Dépenses|Améliorations|Budget/)).toHaveCount(0);

    await page.getByRole('button', { name: 'Ajouter un véhicule' }).click();
    const dialog = page.getByRole('dialog');
    await dialog.getByLabel('Marque *').fill('Mazda');
    await dialog.getByLabel('Modèle *').fill('MX-5');
    await dialog.getByLabel('Utilisation *').selectOption('TRACK');
    await expect(dialog.getByRole('checkbox', { name: 'Assurance' })).not.toBeChecked();
    await expect(dialog.getByRole('checkbox', { name: 'Contrôle technique' })).not.toBeChecked();
    await dialog.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(page).toHaveURL(/#\/garage\/v2$/);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Mazda MX-5');
    expect(requests).toHaveLength(1);
    expect(requests[0]?.body).toMatchObject({
      usage: 'TRACK',
      features: ['CONSUMABLES'],
    });
  });

  test('traite une alerte depuis la vue d’ensemble en enregistrant l’entretien', async ({
    page,
  }) => {
    const requests = await installGarageApi(page);
    await page.goto('/');

    const alert = page.locator('.due__item', { hasText: 'BMW M2 — Plaquettes avant' });
    await expect(alert).toContainText('Échéance dépassée de 4 jours.');
    const redCount = page.locator('.nav__count--danger');
    await expect(redCount).toHaveText('1');
    await alert.locator('.due__summary').click();
    await alert.getByRole('button', { name: 'C’est fait' }).click();
    const dialog = page.getByRole('dialog');
    await expect(dialog.getByLabel('Échéance réalisée')).toHaveValue('s1');
    await dialog.getByLabel('Coût total').fill('240');
    await dialog.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(alert).toHaveCount(0);
    await expect(redCount).toHaveCount(0);
    expect(requests[0]?.path).toBe('/vehicles/v1/maintenance?scheduleId=s1');
    expect(requests[0]?.body).toMatchObject({ type: 'BRAKES', totalCost: 240 });
  });

  test('le bouton Ajouter propose chaque saisie et ouvre la bonne fenêtre', async ({ page }) => {
    await installGarageApi(page);
    await page.goto('/#/garage/v1');
    const add = page.getByRole('button', { name: 'Ajouter', exact: true });

    await add.click();
    await expect(page.getByRole('menuitem')).toHaveCount(7);
    await page.keyboard.press('Escape');
    await expect(page.getByRole('menu')).toHaveCount(0);

    await add.click();
    await page.getByRole('menuitem', { name: 'Dépense' }).click();
    await expect(page.getByRole('dialog')).toContainText('Ajouter une dépense');
  });

  test('sur mobile, la fiche ne déborde pas', async ({ page }) => {
    await installGarageApi(page);
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/#/garage/v1');
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('BMW M2');

    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - window.innerWidth,
    );
    expect(overflow).toBe(0);
  });
});

test.describe('modules', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
    await installGarageApi(page);
  });

  test('un module désactivé disparaît partout, puis revient', async ({ page }) => {
    await page.goto('/#/settings');
    await page.getByRole('switch', { name: 'Mon Garage' }).click();
    const dialog = page.getByRole('dialog');
    await expect(dialog).toContainText('Toutes vos données seront conservées.');
    await dialog.getByRole('button', { name: 'Désactiver' }).click();
    await expect(page.getByRole('link', { name: 'Mon Garage' })).toHaveCount(0);

    // Adresse directe : retour à la vue d'ensemble, sans la carte du module.
    await page.goto('/#/garage/v1');
    await expect(page).toHaveURL(/#\/$/);
    await expect(page.locator('.metrics')).toBeVisible();
    await expect(page.locator('.due')).toHaveCount(0);

    await page.goto('/#/settings');
    await page.getByRole('switch', { name: 'Mon Garage' }).click();
    await page.getByRole('link', { name: 'Mon Garage' }).click();
    await expect(page.locator('.tile')).toHaveCount(1);
  });

  test('sans les tâches ni la météo, la vue d’ensemble garde le reste', async ({ page }) => {
    await page.goto('/#/settings');
    for (const name of ['Tâches', 'Météo']) {
      await page.getByRole('switch', { name }).click();
      await page.getByRole('dialog').getByRole('button', { name: 'Désactiver' }).click();
      await expect(page.getByRole('switch', { name })).not.toBeChecked();
    }

    await page.goto('/#/');
    await expect(page.locator('.metrics__card')).toHaveCount(2);
    await expect(page.getByText('Quotidien')).toHaveCount(0);
    await expect(page.getByText('Météo locale')).toHaveCount(0);
    await expect(page.getByRole('heading', { name: 'Projets en cours' })).toBeVisible();
  });
});
