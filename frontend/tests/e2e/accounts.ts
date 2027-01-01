import type { Page } from '@playwright/test';

/** Mot de passe accepté par le faux serveur. */
export const GOOD_PASSWORD = 'un mot de passe solide';

const TOKENS = {
  accessToken: 'access-e2e',
  tokenType: 'Bearer',
  accessTokenExpiresAt: '2099-01-01T00:00:00Z',
  refreshToken: 'refresh-e2e',
  refreshTokenExpiresAt: '2099-01-01T00:00:00Z',
};

/** Demandes reçues par le faux serveur, pour vérifier ce que l'interface a envoyé. */
export interface AccountRequests {
  register: unknown[];
  forgot: unknown[];
  resend: unknown[];
  reset: unknown[];
}

/**
 * Simule l'API des comptes par e-mail (ADR 0010) sans backend : inscription,
 * connexion par mot de passe, liens reçus par e-mail. Le jeton `valide` est le
 * seul lien accepté ; l'adresse `pas-confirme@example.com` n'est pas confirmée.
 */
export async function installAccountApi(page: Page): Promise<AccountRequests> {
  const requests: AccountRequests = { register: [], forgot: [], resend: [], reset: [] };
  // Aucune requête ne doit atteindre un vrai backend : toute route non simulée répond 404.
  await page.route('**/api/v1/**', (route) =>
    route.fulfill({ status: 404, json: { title: 'Route non simulée', status: 404 } }),
  );
  const problem = (status: number, code: string) => ({
    status,
    json: { type: `urn:scope:problem:${code}`, title: code, status },
  });
  await page.route('**/api/v1/auth/options', (route) =>
    route.fulfill({ json: { google: false, password: true } }),
  );
  await page.route('**/api/v1/auth/register', async (route) => {
    requests.register.push(route.request().postDataJSON());
    await route.fulfill({ status: 202 });
  });
  await page.route('**/api/v1/auth/login', async (route) => {
    const body = route.request().postDataJSON() as { email: string; password: string };
    if (body.password !== GOOD_PASSWORD) await route.fulfill(problem(401, 'invalid-credentials'));
    else if (body.email === 'pas-confirme@example.com')
      await route.fulfill(problem(403, 'email-not-verified'));
    else await route.fulfill({ json: TOKENS });
  });
  await page.route('**/api/v1/auth/forgot-password', async (route) => {
    requests.forgot.push(route.request().postDataJSON());
    await route.fulfill({ status: 202 });
  });
  await page.route('**/api/v1/auth/resend-verification', async (route) => {
    requests.resend.push(route.request().postDataJSON());
    await route.fulfill({ status: 202 });
  });
  await page.route('**/api/v1/auth/verify-email', async (route) => {
    const body = route.request().postDataJSON() as { token: string };
    await route.fulfill(body.token === 'valide' ? { json: TOKENS } : problem(400, 'invalid-link'));
  });
  await page.route('**/api/v1/auth/reset-password', async (route) => {
    const body = route.request().postDataJSON() as { token: string };
    requests.reset.push(body);
    await route.fulfill(body.token === 'valide' ? { json: TOKENS } : problem(400, 'invalid-link'));
  });
  await page.route('**/api/v1/auth/refresh', (route) => route.fulfill({ json: TOKENS }));
  await page.route('**/api/v1/me', (route) =>
    route.fulfill({
      json: {
        id: 'u1',
        email: 'steven@example.com',
        firstName: null,
        displayName: 'Steven',
        language: 'fr',
        theme: 'MIDNIGHT',
        themeStyles: {},
      },
    }),
  );
  return requests;
}
