import { afterEach, describe, expect, it } from 'vitest';
import { createWebPlatform } from './platformAdapter';

const KEY = 'scope.refresh-token';

describe('stockage du refresh token sur le site', () => {
  afterEach(() => {
    localStorage.clear();
    sessionStorage.clear();
  });

  it('garde le jeton après fermeture du navigateur par défaut', async () => {
    const store = createWebPlatform().refreshTokenStore;

    await store.set('jeton', true);

    expect(localStorage.getItem(KEY)).toBe('jeton');
    expect(sessionStorage.getItem(KEY)).toBeNull();
    expect(await store.get()).toBe('jeton');
  });

  it("oublie le jeton à la fermeture si l'on ne veut pas rester connecté", async () => {
    const store = createWebPlatform().refreshTokenStore;
    localStorage.setItem(KEY, 'ancien');

    await store.set('jeton', false);

    expect(sessionStorage.getItem(KEY)).toBe('jeton');
    expect(localStorage.getItem(KEY)).toBeNull();
  });

  it('garde le choix fait à la connexion lors des renouvellements', async () => {
    const store = createWebPlatform().refreshTokenStore;
    await store.set('premier', false);

    await store.set('renouvele');

    expect(sessionStorage.getItem(KEY)).toBe('renouvele');
    expect(localStorage.getItem(KEY)).toBeNull();
  });

  it('efface le jeton des deux stockages', async () => {
    const store = createWebPlatform().refreshTokenStore;
    localStorage.setItem(KEY, 'a');
    sessionStorage.setItem(KEY, 'b');

    await store.clear();

    expect(await store.get()).toBeNull();
  });
});
