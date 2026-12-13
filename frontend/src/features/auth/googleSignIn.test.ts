import { describe, expect, it } from 'vitest';
import { buildGoogleSignInUrl, createRandomToken, parseGoogleSignInFragment } from './googleSignIn';

describe('connexion Google', () => {
  it('construit une URL en flux id_token avec nonce et state', () => {
    const url = new URL(
      buildGoogleSignInUrl({
        clientId: 'client.apps.googleusercontent.com',
        redirectUri: 'https://abc.chromiumapp.org/',
        nonce: 'n',
        state: 's',
      }),
    );

    expect(url.origin + url.pathname).toBe('https://accounts.google.com/o/oauth2/v2/auth');
    expect(Object.fromEntries(url.searchParams)).toMatchObject({
      client_id: 'client.apps.googleusercontent.com',
      redirect_uri: 'https://abc.chromiumapp.org/',
      response_type: 'id_token',
      scope: 'openid email profile',
      nonce: 'n',
      state: 's',
    });
  });

  it('lit un fragment de succès', () => {
    expect(parseGoogleSignInFragment('#state=s&id_token=jeton&authuser=0')).toEqual({
      kind: 'success',
      idToken: 'jeton',
      state: 's',
    });
  });

  it('lit un fragment d’erreur', () => {
    expect(parseGoogleSignInFragment('#error=access_denied&state=s')).toEqual({
      kind: 'error',
      error: 'access_denied',
      state: 's',
    });
  });

  it('ignore un fragment de routage', () => {
    expect(parseGoogleSignInFragment('#/tasks')).toBeNull();
  });

  it('génère des valeurs aléatoires Base64 URL de 256 bits', () => {
    const a = createRandomToken();
    expect(a).toMatch(/^[A-Za-z0-9_-]{43}$/);
    expect(createRandomToken()).not.toBe(a);
  });
});
