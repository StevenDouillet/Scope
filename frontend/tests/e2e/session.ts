import type { Page } from '@playwright/test';

/**
 * Simule une session connectée sans Google ni backend : un refresh token est
 * placé dans le stockage et les routes d'authentification sont interceptées.
 */
export async function signIn(page: Page): Promise<void> {
  // Aucune requête ne doit atteindre un vrai backend (un serveur local peut tourner) :
  // toute route d'API non simulée répond 404. Enregistrée en premier, elle laisse
  // la priorité aux routes simulées ajoutées ensuite.
  await page.route('**/api/v1/**', (route) =>
    route.fulfill({ status: 404, json: { title: 'Route non simulée', status: 404 } }),
  );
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
    theme: 'MIDNIGHT',
    themeStyles: {} as Record<string, unknown>,
  };
  await page.route('**/api/v1/me', (route) => route.fulfill({ json: profile }));
  await page.route('**/api/v1/me/settings', async (route) => {
    const body = route.request().postDataJSON() as {
      displayName: string;
      language: string;
      theme: string;
    };
    profile.displayName = body.displayName.trim() || null;
    profile.language = body.language;
    profile.theme = body.theme;
    await route.fulfill({ json: profile });
  });
  await page.route('**/api/v1/me/themes/*', async (route) => {
    const theme = new URL(route.request().url()).pathname.split('/').at(-1) ?? '';
    profile.themeStyles[theme] = route.request().postDataJSON() as unknown;
    await route.fulfill({ json: profile });
  });
  await page.route('**/api/v1/auth/logout', (route) => route.fulfill({ status: 204 }));
}
