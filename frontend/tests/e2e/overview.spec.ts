import { expect, test } from '@playwright/test';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

test.describe("vue d'ensemble", () => {
  test.use({ geolocation: { latitude: 48.85, longitude: 2.35 }, permissions: ['geolocation'] });

  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
    await page.goto('/');
  });

  test('rassemble raccourcis, indicateurs, échéances et cartes', async ({ page }) => {
    await expect(
      page.getByRole('navigation', { name: 'Raccourcis' }).getByRole('link'),
    ).toHaveCount(9);
    await expect(page.locator('.metrics__card').nth(1)).toContainText('Tâches à traiter5');
    await expect(page.getByText("5 échéances à moins d'un mois · 1 en retard")).toBeVisible();
    await expect(page.getByText('3 à faire · 1 en cours · 1 en attente')).toBeVisible();
    await expect(page.locator('.project-row')).toHaveCount(1);
    await expect(page.locator('.jobs-summary__line')).toHaveCount(2);
    await expect(page.getByText('Relancer · 10 j')).toBeVisible();
    await expect(page.getByText(/ · Semaine \d+ · Paris$/)).toBeVisible();
  });

  test('affiche les compteurs du menu', async ({ page }) => {
    await expect(page.getByRole('link', { name: 'Tâches' }).locator('.nav__count')).toHaveText('5');
    await expect(
      page.getByRole('link', { name: 'Emploi' }).locator('.nav__count--warn'),
    ).toHaveText('1');
  });

  test('fait avancer une tâche et met le compteur à jour', async ({ page }) => {
    const item = page.locator('.item', { hasText: 'Montage pneu audi tt' });
    await item.getByRole('button', { name: 'À faire' }).click();
    await expect(item.getByRole('button', { name: 'En cours' })).toBeVisible();

    // La ligne disparaît dès qu'elle est terminée : un clic, pas `check()`.
    await item.getByRole('checkbox', { name: 'Terminer' }).click();
    await expect(item).toHaveCount(0);
    await expect(page.getByRole('link', { name: 'Tâches' }).locator('.nav__count')).toHaveText('4');
    await expect(page.locator('.metrics__card').nth(1)).toContainText('Tâches à traiter4');
  });

  test('ouvre la fenêtre d’édition depuis une échéance', async ({ page }) => {
    await page.locator('.deadlines__item', { hasText: 'Scope web' }).click();

    await expect(page.getByRole('dialog', { name: 'Modifier le projet' })).toBeVisible();
  });

  test('ouvre un raccourci avec Alt+1', async ({ page }) => {
    await page.route('https://mail.google.com/**', (route) =>
      route.fulfill({ contentType: 'text/html', body: '<title>Gmail</title>' }),
    );
    await expect(page.locator('.strip__link').first()).toBeVisible();

    await page.keyboard.press('Alt+1');

    await expect(page).toHaveURL('https://mail.google.com/');
  });

  test('place le curseur dans la recherche avec / depuis une autre page', async ({ page }) => {
    await page.getByRole('link', { name: 'Tâches' }).click();
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Tâches');

    await page.keyboard.press('/');

    await expect(page).toHaveURL(/#\/$/);
    await expect(page.getByLabel('Recherche')).toBeFocused();
  });

  test('cherche sur Google ou ouvre une adresse', async ({ page }) => {
    await page.route('https://www.google.com/**', (route) =>
      route.fulfill({ contentType: 'text/html', body: '<title>Google</title>' }),
    );

    await page.getByLabel('Recherche').fill('météo paris');
    await page.getByRole('button', { name: 'Rechercher' }).click();

    await expect(page).toHaveURL('https://www.google.com/search?q=m%C3%A9t%C3%A9o%20paris');
  });
});
