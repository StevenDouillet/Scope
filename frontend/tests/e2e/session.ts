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
  await page.route('**/api/v1/me', (route) =>
    route.fulfill({ json: { id: 'u1', email: 'steven@example.com', firstName: 'Steven' } }),
  );
  await page.route('**/api/v1/auth/logout', (route) => route.fulfill({ status: 204 }));
}
