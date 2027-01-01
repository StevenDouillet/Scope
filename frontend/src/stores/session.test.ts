import { createPinia, setActivePinia } from 'pinia';
import { locale, setLocale } from '@/i18n';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { setPlatformForTesting, type PlatformAdapter } from '@/platform/platformAdapter';
import { ApiError } from '@/services/api/apiError';
import { authApi, type TokenResponse } from '@/services/api/authApi';
import { PENDING_SIGN_IN_KEY, useSessionStore } from './session';

const tokens = (suffix: string): TokenResponse => ({
  accessToken: `access-${suffix}`,
  tokenType: 'Bearer',
  accessTokenExpiresAt: '2026-12-14T10:15:00Z',
  refreshToken: `refresh-${suffix}`,
  refreshTokenExpiresAt: '2027-01-13T10:00:00Z',
});

function fakePlatform(initialRefreshToken: string | null = null) {
  let stored = initialRefreshToken;
  let persistent: boolean | undefined;
  const adapter: PlatformAdapter = {
    target: 'web',
    googleRedirectUri: 'http://localhost:5173/',
    openGoogleSignIn: vi.fn(() => Promise.resolve(null)),
    faviconUrl: () => '',
    localCache: { get: () => Promise.resolve(null), set: () => Promise.resolve() },
    refreshTokenStore: {
      get: () => Promise.resolve(stored),
      set: (token, keep) => {
        stored = token;
        persistent = keep;
        return Promise.resolve();
      },
      clear: () => {
        stored = null;
        return Promise.resolve();
      },
    },
  };
  return { adapter, stored: () => stored, persistent: () => persistent };
}

describe('session', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    sessionStorage.clear();
    vi.spyOn(authApi, 'me').mockResolvedValue({
      id: 'u1',
      email: 'steven@example.com',
      firstName: 'Steven',
      displayName: null,
      language: 'fr',
      theme: 'MIDNIGHT',
      themeStyles: {},
    });
  });

  afterEach(() => {
    setPlatformForTesting(null);
  });

  describe('réglages', () => {
    it('applique la langue du compte dès que le profil est chargé', async () => {
      setPlatformForTesting(fakePlatform('refresh').adapter);
      vi.spyOn(authApi, 'refresh').mockResolvedValue(tokens('nouveau'));
      vi.spyOn(authApi, 'me').mockResolvedValue({
        id: 'u1',
        email: 'steven@example.com',
        firstName: 'Steven',
        displayName: null,
        language: 'en',
        theme: 'MIDNIGHT',
        themeStyles: {},
      });
      const session = useSessionStore();

      await session.initialize(null);

      expect(locale.value).toBe('en');
      expect(session.displayName).toBeNull();
      setLocale('fr');
    });

    it('enregistre nom et langue puis les applique', async () => {
      const update = vi.spyOn(authApi, 'updateSettings').mockResolvedValue({
        id: 'u1',
        email: 'steven@example.com',
        firstName: 'Steven',
        displayName: 'Steve',
        language: 'en',
        theme: 'MIDNIGHT',
        themeStyles: {},
      });
      const session = useSessionStore();

      await session.updateSettings({ displayName: 'Steve', language: 'en', theme: 'MIDNIGHT' });

      expect(update).toHaveBeenCalledWith({
        displayName: 'Steve',
        language: 'en',
        theme: 'MIDNIGHT',
      });
      expect(session.displayName).toBe('Steve');
      expect(locale.value).toBe('en');
      setLocale('fr');
    });
  });

  describe('au démarrage', () => {
    it('reste déconnectée sans refresh token, sans appeler le serveur', async () => {
      setPlatformForTesting(fakePlatform().adapter);
      const refresh = vi.spyOn(authApi, 'refresh');
      const session = useSessionStore();

      await session.initialize(null);

      expect(session.status).toBe('anonymous');
      expect(refresh).not.toHaveBeenCalled();
    });

    it('restaure la session avec le refresh token stocké et le fait tourner', async () => {
      const platform = fakePlatform('refresh-ancien');
      setPlatformForTesting(platform.adapter);
      vi.spyOn(authApi, 'refresh').mockResolvedValue(tokens('nouveau'));
      const session = useSessionStore();

      await session.initialize(null);

      expect(session.status).toBe('authenticated');
      expect(session.firstName).toBe('Steven');
      expect(platform.stored()).toBe('refresh-nouveau');
    });

    it('oublie un refresh token refusé par le serveur', async () => {
      const platform = fakePlatform('refresh-expire');
      setPlatformForTesting(platform.adapter);
      vi.spyOn(authApi, 'refresh').mockRejectedValue(
        new ApiError({ status: 401, title: 'Session expirée' }),
      );
      const session = useSessionStore();

      await session.initialize(null);

      expect(session.status).toBe('anonymous');
      expect(platform.stored()).toBeNull();
    });

    it('garde le refresh token si le serveur est injoignable', async () => {
      const platform = fakePlatform('refresh-ok');
      setPlatformForTesting(platform.adapter);
      vi.spyOn(authApi, 'refresh').mockRejectedValue(
        new ApiError({ status: 0, title: 'Serveur injoignable' }),
      );
      const session = useSessionStore();

      await session.initialize(null);

      expect(session.status).toBe('anonymous');
      expect(platform.stored()).toBe('refresh-ok');
    });
  });

  describe('retour de Google', () => {
    it('échange l’ID token avec le nonce mémorisé quand le state correspond', async () => {
      setPlatformForTesting(fakePlatform().adapter);
      sessionStorage.setItem(PENDING_SIGN_IN_KEY, JSON.stringify({ nonce: 'n', state: 's' }));
      const login = vi.spyOn(authApi, 'loginWithGoogle').mockResolvedValue(tokens('a'));
      const session = useSessionStore();

      await session.initialize('#id_token=jeton&state=s');

      expect(login).toHaveBeenCalledWith('jeton', 'n');
      expect(session.status).toBe('authenticated');
      expect(sessionStorage.getItem(PENDING_SIGN_IN_KEY)).toBeNull();
    });

    it('refuse un state inattendu sans appeler le serveur', async () => {
      setPlatformForTesting(fakePlatform().adapter);
      sessionStorage.setItem(PENDING_SIGN_IN_KEY, JSON.stringify({ nonce: 'n', state: 's' }));
      const login = vi.spyOn(authApi, 'loginWithGoogle');
      const session = useSessionStore();

      await session.initialize('#id_token=jeton&state=pirate');

      expect(login).not.toHaveBeenCalled();
      expect(session.status).toBe('anonymous');
      expect(session.error).toBe('La connexion a expiré, recommence.');
    });

    it('affiche le message du serveur pour un compte non autorisé', async () => {
      setPlatformForTesting(fakePlatform().adapter);
      sessionStorage.setItem(PENDING_SIGN_IN_KEY, JSON.stringify({ nonce: 'n', state: 's' }));
      vi.spyOn(authApi, 'loginWithGoogle').mockRejectedValue(
        new ApiError({
          status: 403,
          title: 'Compte non autorisé',
          detail: "Ce compte Google n'a pas accès à Scope.",
        }),
      );
      const session = useSessionStore();

      await session.initialize('#id_token=jeton&state=s');

      expect(session.error).toBe("Ce compte Google n'a pas accès à Scope.");
    });
  });

  describe('connexion par mot de passe', () => {
    it('ouvre la session et respecte « Se souvenir de moi »', async () => {
      const platform = fakePlatform();
      setPlatformForTesting(platform.adapter);
      const login = vi.spyOn(authApi, 'loginWithPassword').mockResolvedValue(tokens('mdp'));
      const session = useSessionStore();

      await session.signInWithPassword(' steven@example.com ', 'un mot de passe', false);

      expect(login).toHaveBeenCalledWith('steven@example.com', 'un mot de passe');
      expect(session.status).toBe('authenticated');
      expect(platform.stored()).toBe('refresh-mdp');
      expect(platform.persistent()).toBe(false);
    });

    it('propage le refus du serveur sans ouvrir de session', async () => {
      setPlatformForTesting(fakePlatform().adapter);
      const refused = new ApiError({ status: 401, title: 'Connexion impossible' });
      vi.spyOn(authApi, 'loginWithPassword').mockRejectedValue(refused);
      const session = useSessionStore();

      await expect(session.signInWithPassword('a@example.com', 'x', true)).rejects.toBe(refused);
      expect(session.status).not.toBe('authenticated');
    });
  });

  it('regroupe les renouvellements simultanés en un seul appel', async () => {
    setPlatformForTesting(fakePlatform('refresh-1').adapter);
    const refresh = vi.spyOn(authApi, 'refresh').mockResolvedValue(tokens('2'));
    const session = useSessionStore();

    const results = await Promise.all([session.refreshAccessToken(), session.refreshAccessToken()]);

    expect(results).toEqual([true, true]);
    expect(refresh).toHaveBeenCalledTimes(1);
  });

  describe('plusieurs onglets', () => {
    afterEach(() => {
      Reflect.deleteProperty(navigator, 'locks');
    });

    it('renouvelle chacun son tour avec le dernier refresh token stocké', async () => {
      // Verrou Web Locks minimal : les tâches s'exécutent l'une après l'autre.
      let queue: Promise<unknown> = Promise.resolve();
      Object.defineProperty(navigator, 'locks', {
        configurable: true,
        value: {
          request: (_name: string, task: () => Promise<unknown>) => {
            const run = queue.then(task);
            queue = run.catch(() => undefined);
            return run;
          },
        },
      });
      const platform = fakePlatform('refresh-1');
      setPlatformForTesting(platform.adapter);
      const refresh = vi
        .spyOn(authApi, 'refresh')
        .mockImplementation((token) => Promise.resolve(tokens(token === 'refresh-1' ? '2' : '3')));
      const firstTab = useSessionStore(createPinia());
      const secondTab = useSessionStore(createPinia());

      const results = await Promise.all([
        firstTab.refreshAccessToken(),
        secondTab.refreshAccessToken(),
      ]);

      expect(results).toEqual([true, true]);
      expect(refresh.mock.calls.map(([token]) => token)).toEqual(['refresh-1', 'refresh-2']);
      expect(platform.stored()).toBe('refresh-3');
    });
  });

  it('révoque le refresh token à la déconnexion', async () => {
    const platform = fakePlatform('refresh-1');
    setPlatformForTesting(platform.adapter);
    const logout = vi.spyOn(authApi, 'logout').mockResolvedValue(undefined);
    const session = useSessionStore();

    await session.signOut();

    expect(logout).toHaveBeenCalledWith('refresh-1');
    expect(platform.stored()).toBeNull();
    expect(session.status).toBe('anonymous');
  });

  it('ne ressuscite pas la session si un renouvellement se termine après la déconnexion', async () => {
    const platform = fakePlatform('refresh-1');
    setPlatformForTesting(platform.adapter);
    vi.spyOn(authApi, 'logout').mockResolvedValue(undefined);
    let answer: (value: TokenResponse) => void = () => undefined;
    vi.spyOn(authApi, 'refresh').mockReturnValue(
      new Promise((resolve) => {
        answer = resolve;
      }),
    );
    const session = useSessionStore();

    const renewal = session.refreshAccessToken();
    await vi.waitFor(() => {
      expect(authApi.refresh).toHaveBeenCalled();
    });
    await session.signOut();
    answer(tokens('2'));

    expect(await renewal).toBe(false);
    expect(platform.stored()).toBeNull();
  });
});
