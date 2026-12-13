import { expect, test } from '@playwright/test';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

test.describe('page Météo', () => {
  test.use({ geolocation: { latitude: 48.85, longitude: 2.35 }, permissions: ['geolocation'] });

  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
    await page.goto('/#/weather');
  });

  test('localise, nomme la ville et affiche la prévision', async ({ page }) => {
    await expect(page.getByRole('heading', { name: 'Météo · Paris' })).toBeVisible();
    await expect(page.getByText('Paris, France · mis à jour 10:15')).toBeVisible();
    await expect(page.getByText(/^Couvert · 6°C · /)).toBeVisible();
    await expect(
      page.getByText('Risque élevé vers 18:00 (60%). Pense au parapluie.'),
    ).toBeVisible();
    await expect(page.locator('.notice .tag')).toHaveText('Pluie');
    await expect(page.locator('.week--detailed .week__row')).toHaveCount(7);
  });

  test('bascule entre 24 heures et 7 jours', async ({ page }) => {
    await page.getByRole('tab', { name: '7 jours' }).click();
    await expect(page.getByText('MIN / MAX · PLUIE')).toBeVisible();
    await expect(page.getByRole('tab', { name: '7 jours' })).toHaveAttribute(
      'aria-selected',
      'true',
    );

    await page.getByRole('tab', { name: '24 heures' }).click();
    await expect(
      page.getByRole('img', { name: 'Température des prochaines 24 heures' }),
    ).toBeVisible();
  });

  test('réaffiche le relevé gardé sans redemander la météo', async ({ page }) => {
    await expect(page.getByText('Paris, France · mis à jour 10:15')).toBeVisible();
    let calls = 0;
    page.on('request', (request) => {
      if (request.url().includes('/api/v1/weather')) calls += 1;
    });

    await page.reload();

    await expect(page.getByText('Paris, France · mis à jour 10:15')).toBeVisible();
    expect(calls).toBe(0);
  });
});
