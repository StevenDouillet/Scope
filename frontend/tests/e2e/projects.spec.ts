import { expect, test, type Page } from '@playwright/test';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

const column = (page: Page, name: string) => page.getByRole('region', { name });
const card = (page: Page, title: string) => page.locator('.project', { hasText: title });

test.describe('page Projets', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
    await page.goto('/#/projects');
  });

  test('affiche le kanban avec progression et compteurs', async ({ page }) => {
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Projets');
    await expect(page.getByText('· 1 en cours, 2 idées')).toBeVisible();
    await expect(column(page, 'En cours')).toContainText('Scope web');
    await expect(column(page, 'Finis')).toContainText('Prendre un VPS');
    await expect(card(page, 'Scope web').locator('.project__progress small')).toHaveText('1/4');
  });

  test('ajoute une idée de projet', async ({ page }) => {
    await page.getByPlaceholder('Nouvelle idée de projet…').fill('Cabane jardin');
    await page.keyboard.press('Enter');

    await expect(column(page, 'Idées')).toContainText('Cabane jardin');
    await expect(page.getByText('· 1 en cours, 3 idées')).toBeVisible();
  });

  test('déplace un projet par glisser-déposer', async ({ page }) => {
    await card(page, 'Atelier garage').dragTo(column(page, 'En pause'));

    await expect(column(page, 'En pause')).toContainText('Atelier garage');
  });

  test('change le statut depuis le sélecteur de la carte', async ({ page }) => {
    await card(page, 'Scope mobile').getByLabel('Statut du projet').selectOption('ACTIVE');

    await expect(column(page, 'En cours')).toContainText('Scope mobile');
  });

  test('ajoute, coche et supprime des sous-tâches', async ({ page }) => {
    const project = card(page, 'Atelier garage');
    await project.getByRole('button', { name: '＋ Ajouter des étapes' }).click();
    await project.getByPlaceholder('＋ Sous-tâche…').fill('Établi');
    await page.keyboard.press('Enter');
    await expect(project.locator('.project__progress small')).toHaveText('0/1');

    await project.getByRole('checkbox', { name: 'Terminer' }).check();
    await expect(project.locator('.project__progress small')).toHaveText('1/1');

    await project.locator('li').hover();
    await project.getByRole('button', { name: 'Supprimer la sous-tâche' }).click();
    await expect(project.locator('li')).toHaveCount(0);
  });

  test('modifie la deadline dans la fenêtre d’édition', async ({ page }) => {
    await card(page, 'Scope mobile').hover();
    await card(page, 'Scope mobile').getByRole('button', { name: 'Modifier' }).click();
    const dialog = page.getByRole('dialog', { name: 'Modifier le projet' });
    await dialog.locator('input[type="date"]').fill('2099-03-01');
    await dialog.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(page.getByRole('status')).toHaveText('Modifications enregistrées');
    await expect(card(page, 'Scope mobile').locator('.deadline')).toBeVisible();
  });

  test('filtre par étiquette', async ({ page }) => {
    await page
      .locator('.tag-bar')
      .getByRole('button', { name: /^Scope/ })
      .click();

    await expect(page.locator('.project')).toHaveCount(2);
  });

  test('supprime un projet après confirmation', async ({ page }) => {
    page.once('dialog', (dialog) => void dialog.accept());
    await card(page, 'Voyage Japon').hover();
    await card(page, 'Voyage Japon').getByRole('button', { name: 'Supprimer le projet' }).click();

    await expect(card(page, 'Voyage Japon')).toHaveCount(0);
  });
});
