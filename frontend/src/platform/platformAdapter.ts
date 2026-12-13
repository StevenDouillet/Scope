/** Stockage persistant du refresh token, propre à chaque plateforme. */
export interface RefreshTokenStore {
  get(): Promise<string | null>;
  set(token: string): Promise<void>;
  clear(): Promise<void>;
}

/**
 * Différences entre le site web et l'extension Chrome (ADR 0005).
 *
 * Le reste de l'application ne connaît que cette interface ; l'implémentation
 * est choisie au build selon le mode Vite (`web` ou `extension`).
 */
export interface PlatformAdapter {
  /** Cible du build, utile au diagnostic. */
  readonly target: 'web' | 'extension';
  /** URL de retour à déclarer dans la console Google pour cette plateforme. */
  readonly googleRedirectUri: string;
  /**
   * Ouvre la page de connexion Google.
   *
   * @param url - URL construite par `buildGoogleSignInUrl`.
   * @returns Le fragment de retour (extension), ou `null` quand la page entière
   *   est redirigée (site) : le retour est alors traité au rechargement.
   */
  openGoogleSignIn(url: string): Promise<string | null>;
  readonly refreshTokenStore: RefreshTokenStore;
}

const REFRESH_TOKEN_KEY = 'scope.refresh-token';

/** Site web : redirection pleine page, refresh token en `localStorage` (risque XSS accepté, ADR 0004). */
export function createWebPlatform(): PlatformAdapter {
  return {
    target: 'web',
    googleRedirectUri: `${window.location.origin}${window.location.pathname}`,
    openGoogleSignIn(url) {
      window.location.assign(url);
      return Promise.resolve(null);
    },
    refreshTokenStore: {
      get: () => Promise.resolve(localStorage.getItem(REFRESH_TOKEN_KEY)),
      set(token) {
        localStorage.setItem(REFRESH_TOKEN_KEY, token);
        return Promise.resolve();
      },
      clear() {
        localStorage.removeItem(REFRESH_TOKEN_KEY);
        return Promise.resolve();
      },
    },
  };
}

/** Extension Chrome : fenêtre `chrome.identity`, refresh token en `chrome.storage.local`. */
export function createExtensionPlatform(): PlatformAdapter {
  return {
    target: 'extension',
    googleRedirectUri: chrome.identity.getRedirectURL(),
    async openGoogleSignIn(url) {
      const redirect = await chrome.identity.launchWebAuthFlow({ url, interactive: true });
      return redirect ? new URL(redirect).hash : '';
    },
    refreshTokenStore: {
      async get() {
        const items = await chrome.storage.local.get(REFRESH_TOKEN_KEY);
        const value = items[REFRESH_TOKEN_KEY];
        return typeof value === 'string' ? value : null;
      },
      set: (token) => chrome.storage.local.set({ [REFRESH_TOKEN_KEY]: token }),
      clear: () => chrome.storage.local.remove(REFRESH_TOKEN_KEY),
    },
  };
}

let current: PlatformAdapter | null = null;

/** Plateforme de l'exécution courante, créée au premier appel. */
export function platform(): PlatformAdapter {
  current ??=
    import.meta.env.MODE === 'extension' ? createExtensionPlatform() : createWebPlatform();
  return current;
}

/** Remplace la plateforme (tests uniquement). */
export function setPlatformForTesting(adapter: PlatformAdapter | null): void {
  current = adapter;
}
