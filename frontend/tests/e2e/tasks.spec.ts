import { expect, test, type Page } from '@playwright/test';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

const column = (page: Page, name: string) => page.getByRole('region', { name });
const card = (page: Page, title: string) => page.locator('.task', { hasText: title });

test.describe('page Tâches', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
    await page.goto('/#/tasks');
  });

  test('affiche le kanban avec les tâches réparties par statut', async ({ page }) => {
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Tâches');
    await expect(page.getByText('· 5 à traiter')).toBeVisible();
    await expect(column(page, 'En cours')).toContainText('TT sondes + frein');
    await expect(column(page, 'Terminées')).toContainText('Prendre un VPS');
    await expect(card(page, 'TT sondes + frein').locator('.deadline')).toHaveText('Demain');
    await expect(card(page, 'Montage pneu audi tt').locator('.deadline')).toHaveText(
      'En retard de 3 j',
    );
  });

  test('ajoute une tâche dans une colonne avec Entrée', async ({ page }) => {
    await column(page, 'À faire')
      .getByRole('button', { name: /Nouvelle tâche/ })
      .click();
    await page.getByPlaceholder('Nouvelle tâche…').fill('Planches cuisine');
    await page.keyboard.press('Enter');

    await expect(column(page, 'À faire')).toContainText('Planches cuisine');
    await expect(page.getByText('· 6 à traiter')).toBeVisible();
  });

  test('déplace une carte par glisser-déposer', async ({ page }) => {
    await card(page, 'TT filtre carburant').dragTo(column(page, 'En attente'));

    await expect(column(page, 'En attente')).toContainText('TT filtre carburant');
  });

  test('ordonne les cartes d’une colonne, et l’ordre reste après rechargement', async ({
    page,
  }) => {
    const titles = column(page, 'À faire').locator('.task__text');
    await expect(titles.first()).toBeVisible();
    const before = await titles.allTextContents();
    expect(before.length).toBeGreaterThan(2);
    const last = column(page, 'À faire').locator('[data-card-id]').last();

    await last.dragTo(column(page, 'À faire').locator('[data-card-id]').first(), {
      targetPosition: { x: 40, y: 3 },
    });
    const expected = [before.at(-1) ?? '', ...before.slice(0, -1)];
    await expect(titles).toHaveText(expected);

    await page.goto('/#/projects');
    await page.goto('/#/tasks');
    await expect(titles).toHaveText(expected);
  });

  test('garde les colonnes d’arrivée à l’écran depuis le bas d’une longue colonne', async ({
    page,
  }) => {
    await column(page, 'À faire')
      .getByRole('button', { name: /Nouvelle tâche/ })
      .click();
    const cards = column(page, 'À faire').locator('[data-card-id]');
    await expect(cards).toHaveCount(3);
    for (let count = 4; count <= 14; count++) {
      await page.getByPlaceholder('Nouvelle tâche…').fill(`Tâche ${String(count)}`);
      await page.keyboard.press('Enter');
      await expect(cards).toHaveCount(count);
    }
    const title = await cards.last().locator('.task__text').innerText();
    await cards.last().scrollIntoViewIfNeeded();
    await page.mouse.wheel(0, 3000);

    await expect(column(page, 'Terminées').getByRole('heading')).toBeInViewport();
    await cards.last().dragTo(column(page, 'Terminées'));

    await expect(column(page, 'Terminées')).toContainText(title);
  });

  test('termine une tâche avec la case à cocher', async ({ page }) => {
    await card(page, 'Kdo tee shirts').getByRole('checkbox').check();

    await expect(column(page, 'Terminées')).toContainText('Kdo tee shirts');
  });

  test('renomme une tâche au double-clic', async ({ page }) => {
    await card(page, 'Prendre un VPS').locator('.task__text').dblclick();
    await page.getByLabel('Titre de la tâche').fill('Prendre un VPS OVH');
    await page.keyboard.press('Enter');

    await expect(card(page, 'Prendre un VPS OVH')).toBeVisible();
  });

  test('modifie la deadline dans la fenêtre d’édition', async ({ page }) => {
    await card(page, 'Kdo tee shirts').hover();
    await card(page, 'Kdo tee shirts').getByRole('button', { name: 'Modifier' }).click();
    const dialog = page.getByRole('dialog', { name: 'Modifier la tâche' });
    await dialog.locator('input[type="date"]').fill('2099-01-15');
    await dialog.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(dialog).toBeHidden();
    await expect(page.getByRole('status')).toHaveText('Modifications enregistrées');
    await expect(card(page, 'Kdo tee shirts').locator('.deadline')).toBeVisible();
  });

  test('filtre par étiquette', async ({ page }) => {
    await page.locator('.tag-bar').getByRole('button', { name: /^TT/ }).click();

    await expect(page.locator('.task')).toHaveCount(3);
    await page.getByRole('button', { name: '✕ Retirer le filtre' }).click();
    await expect(page.locator('.task')).toHaveCount(6);
  });

  test('supprime une tâche', async ({ page }) => {
    await card(page, 'Prendre un VPS').hover();
    await card(page, 'Prendre un VPS').getByRole('button', { name: 'Supprimer' }).click();

    await expect(card(page, 'Prendre un VPS')).toHaveCount(0);
  });

  test('place le curseur dans « Nouvelle tâche… » avec la touche T depuis une autre page', async ({
    page,
  }) => {
    await page.goto('/#/weather');
    await page.locator('body').click();
    await page.keyboard.press('t');

    await expect(page).toHaveURL(/#\/tasks$/);
    await expect(page.getByPlaceholder('Nouvelle tâche…')).toBeFocused();
  });
});
