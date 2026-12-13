import type { Page } from '@playwright/test';

/**
 * Simule une session connectée sans Google ni backend : un refresh token est
 * placé dans le stockage et les routes d'authentification sont interceptées.
 */
export async function signIn(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem('scope.refresh-token', 'refresh-e2e');
  });
  await page.route('**/api/v1/auth/refresh', (route) =>
    route.fulfill({
      json: {
        accessToken: 'access-e2e',
        tokenType: 'Bearer',
        accessTokenExpiresAt: '2099-01-01T00:00:00Z',
        refreshToken: 'refresh-e2e',
        refreshTokenExpiresAt: '2099-01-01T00:00:00Z',
      },
    }),
  );
  // Profil gardé en mémoire : la page Réglages le modifie comme le ferait le serveur.
  const profile = {
    id: 'u1',
    email: 'steven@example.com',
    firstName: 'Steven',
    displayName: 'Steven' as string | null,
    language: 'fr',
  };
  await page.route('**/api/v1/me', (route) => route.fulfill({ json: profile }));
  await page.route('**/api/v1/me/settings', async (route) => {
    const body = route.request().postDataJSON() as { displayName: string; language: string };
    profile.displayName = body.displayName.trim() || null;
    profile.language = body.language;
    await route.fulfill({ json: profile });
  });
  await page.route('**/api/v1/auth/logout', (route) => route.fulfill({ status: 204 }));
}
