import { expect, test, type Page } from '@playwright/test';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

const column = (page: Page, name: string) => page.getByRole('region', { name });
const card = (page: Page, title: string) => page.locator('.project', { hasText: title });
const delivered = (page: Page) => page.getByRole('navigation', { name: 'Livrés' });

test.describe('page Projets', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
    await page.goto('/#/projects');
  });

  test('affiche le kanban avec progression et compteurs', async ({ page }) => {
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Projets');
    await expect(page.getByText('Glisse un projet')).toHaveCount(0);
    await expect(column(page, 'En cours')).toContainText('Scope web');
    await expect(column(page, 'Livrés')).toHaveCount(0);
    await expect(delivered(page)).toContainText('Prendre un VPS');
    await expect(card(page, 'Scope web').locator('.project__progress small')).toHaveText('1/4');
  });

  test('ouvre le kanban d’un projet et y fait avancer une carte', async ({ page }) => {
    await card(page, 'Atelier garage')
      .getByRole('link', { name: /Ouvrir le kanban/ })
      .click();
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Atelier garage');

    await column(page, 'À faire')
      .getByRole('button', { name: /Nouvelle carte/ })
      .click();
    await page.getByPlaceholder('Nouvelle carte…').fill('Établi');
    await page.keyboard.press('Enter');
    await expect(column(page, 'À faire')).toContainText('Établi');

    await page.locator('.step', { hasText: 'Établi' }).dragTo(column(page, 'En cours'));
    await expect(column(page, 'En cours')).toContainText('Établi');

    await page.getByRole('checkbox', { name: 'Terminer' }).click();
    await expect(column(page, 'Terminé')).toContainText('Établi');
  });

  test('range un projet livré dans le bandeau, d’où l’on ouvre son kanban', async ({ page }) => {
    await card(page, 'Scope web').getByLabel('Statut du projet').selectOption('DONE');

    await expect(card(page, 'Scope web')).toHaveCount(0);
    await delivered(page).getByRole('link', { name: 'Scope web' }).click();
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Scope web');
  });

  test('supprime un projet depuis sa page', async ({ page }) => {
    page.once('dialog', (dialog) => void dialog.accept());
    await delivered(page).getByRole('link', { name: 'Prendre un VPS' }).click();
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Prendre un VPS');
    await page.getByRole('button', { name: 'Supprimer le projet' }).click();

    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Projets');
    await expect(delivered(page)).toHaveCount(0);
  });

  test('donne un logo à un projet puis le retire', async ({ page }) => {
    await delivered(page).getByRole('link', { name: 'Prendre un VPS' }).click();
    const edit = page.getByRole('button', { name: 'Modifier le projet' });
    await edit.click();
    await page.getByLabel('Choisir un logo').setInputFiles('src/assets/brand/scope-mark.svg');
    await expect(page.getByRole('dialog').getByRole('button', { name: 'Retirer' })).toBeVisible();
    await page.getByRole('button', { name: 'Enregistrer' }).click();

    await page.getByRole('link', { name: '← Projets' }).click();
    await expect(delivered(page).locator('img')).toHaveAttribute('src', /^data:image\/png;base64,/);

    await delivered(page).getByRole('link', { name: 'Prendre un VPS' }).click();
    await edit.click();
    await page.getByRole('button', { name: 'Retirer' }).click();
    await page.getByRole('button', { name: 'Enregistrer' }).click();
    await page.getByRole('link', { name: '← Projets' }).click();
    await expect(delivered(page).getByText('PU')).toBeVisible();
    await expect(delivered(page).locator('img')).toHaveCount(0);
  });

  test('refuse un fichier qui n’est pas une image', async ({ page }) => {
    await card(page, 'Scope web').getByRole('button', { name: 'Modifier' }).click();
    await page
      .getByLabel('Choisir un logo')
      .setInputFiles({ name: 'a.png', mimeType: 'image/png', buffer: Buffer.from('texte') });

    await expect(page.getByRole('alert')).toHaveText('Ce fichier n’est pas une image lisible.');
  });

  test('ajoute un projet dans une colonne', async ({ page }) => {
    await column(page, 'En pause')
      .getByRole('button', { name: /Nouveau projet/ })
      .click();
    await page.getByPlaceholder('Nouveau projet…').fill('Cabane jardin');
    await page.keyboard.press('Enter');

    await expect(column(page, 'En pause')).toContainText('Cabane jardin');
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
