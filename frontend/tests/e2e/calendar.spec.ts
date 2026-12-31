import { expect, test } from '@playwright/test';
import { installCalendarApi } from './calendarApi';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

test.describe('calendrier', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
  });

  test('relie un premier calendrier, en gardant la saisie si le lien est refusé', async ({
    page,
  }) => {
    await installCalendarApi(page, false);
    await page.goto('/#/calendar');

    await page.getByRole('button', { name: 'Ajouter un calendrier' }).click();
    const dialog = page.getByRole('dialog');
    await dialog.getByLabel('Nom').fill('iPhone');
    await dialog.getByLabel('Lien du calendrier').fill('webcal://p1.icloud.com/refused');
    await dialog.getByRole('button', { name: 'Enregistrer' }).click();
    await expect(dialog.getByRole('alert')).toHaveText('Ce lien ne marche plus.');
    await expect(dialog.getByLabel('Nom')).toHaveValue('iPhone');

    await dialog.getByLabel('Lien du calendrier').fill('webcal://p1.icloud.com/ok');
    await dialog.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(dialog).toHaveCount(0);
    await expect(page.locator('.source')).toContainText('iPhone');
    await expect(page.locator('.month__day--today')).toContainText('Vacances');
  });

  test('ouvre un événement, change de jour et masque un calendrier', async ({ page }) => {
    await installCalendarApi(page);
    await page.goto('/#/calendar');

    const side = page.locator('.calendar__side');
    await expect(side).toContainText('Aujourd’hui');
    await side.getByRole('button', { name: /Point projet/ }).click();
    const dialog = page.getByRole('dialog');
    await expect(dialog).toContainText('23:00 – 23:59');
    await expect(dialog.getByRole('link')).toHaveAttribute('href', 'https://meet.example.com/abc');
    await dialog.getByRole('button', { name: 'Fermer' }).click();

    await page.getByRole('button', { name: 'Mois suivant' }).click();
    await page.locator('.month__day').nth(15).click();
    await expect(side).toContainText('Rien de prévu.');
    await page.getByRole('button', { name: 'Aujourd’hui', exact: true }).click();
    await expect(side.locator('.events__item')).toHaveCount(2);

    await page.getByRole('switch', { name: 'Afficher Perso' }).click();
    await expect(page.locator('.month__event')).toHaveCount(0);
  });

  test('montre les prochains événements sur la vue d’ensemble', async ({ page }) => {
    await installCalendarApi(page);
    await page.goto('/');

    const card = page.locator('.card', { hasText: '7 prochains jours' });
    await expect(card.locator('.events__item')).toHaveCount(2);
    await card.getByRole('button', { name: 'Ouvrir' }).click();
    await expect(page).toHaveURL(/#\/calendar$/);
  });
});
