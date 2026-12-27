import { expect, test, type Page } from '@playwright/test';
import { installFakeApi } from './fakeApi';
import { signIn } from './session';

const column = (page: Page, name: string) => page.getByRole('region', { name });
const card = (page: Page, company: string) => page.locator('.job', { hasText: company });

test.describe('page Recherche d’emploi', () => {
  test.beforeEach(async ({ page }) => {
    await signIn(page);
    await installFakeApi(page);
    await page.goto('/#/job-search');
  });

  test('affiche les indicateurs et le kanban', async ({ page }) => {
    await expect(page.getByRole('heading', { level: 1 })).toHaveText("Recherche d'emploi");
    const stats = page.locator('.job-stats__card');
    await expect(stats.nth(0)).toContainText('Candidatures envoyées4');
    await expect(stats.nth(3)).toContainText('À relancer1');
    await expect(column(page, 'Entretien')).toContainText('Doctolib');
    await expect(card(page, 'Doctolib').locator('a')).toHaveText('welcometothejungle.com ↗');
  });

  test('ajoute une candidature', async ({ page }) => {
    await column(page, 'Entretien')
      .getByRole('button', { name: /Nouvelle candidature/ })
      .click();
    await page.getByPlaceholder('Entreprise').fill('Mistral AI');
    await page.getByPlaceholder('Poste', { exact: true }).fill('Ingénieur backend');
    await page.getByRole('button', { name: 'Ajouter', exact: true }).click();

    await expect(page.getByRole('status')).toHaveText('Candidature « Mistral AI » ajoutée');
    await expect(column(page, 'Entretien')).toContainText('Mistral AI');
  });

  test('relance une candidature sans nouvelles', async ({ page }) => {
    await expect(card(page, 'Qonto').locator('.tag.warn')).toHaveText(
      'À relancer · 10 j sans nouvelles',
    );

    await card(page, 'Qonto').getByRole('button', { name: "J'ai relancé" }).click();

    await expect(card(page, 'Qonto').locator('.tag.warn')).toHaveCount(0);
    await expect(card(page, 'Qonto')).toContainText("dernier mouvement aujourd'hui");
  });

  test('déplace une candidature par glisser-déposer', async ({ page }) => {
    await card(page, 'Back Market').dragTo(column(page, 'Postulé'));

    await expect(column(page, 'Postulé')).toContainText('Back Market');
    await expect(card(page, 'Back Market')).toContainText('Postulé le');
  });

  test('modifie notes et deadline dans la fenêtre d’édition', async ({ page }) => {
    await card(page, 'Alan').hover();
    await card(page, 'Alan').getByRole('button', { name: 'Modifier' }).click();
    const dialog = page.getByRole('dialog', { name: 'Modifier la candidature' });
    await dialog.getByLabel('Notes').fill('Process en 3 étapes');
    await dialog.locator('input[type="date"]').fill('2099-02-01');
    await dialog.getByRole('button', { name: 'Enregistrer' }).click();

    await expect(page.getByRole('status')).toHaveText('Modifications enregistrées');
    await expect(card(page, 'Alan').locator('.job__notes')).toHaveText('Process en 3 étapes');
  });

  test('supprime une candidature après confirmation', async ({ page }) => {
    page.once('dialog', (dialog) => void dialog.accept());
    await card(page, 'Swile').hover();
    await card(page, 'Swile').getByRole('button', { name: 'Supprimer la candidature' }).click();

    await expect(card(page, 'Swile')).toHaveCount(0);
  });
});
