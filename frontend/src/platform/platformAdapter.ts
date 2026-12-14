/** Stockage du refresh token, propre à chaque plateforme. */
export interface RefreshTokenStore {
  get(): Promise<string | null>;
  /**
   * @param token - Refresh token à garder.
   * @param persistent - `false` : oublié à la fermeture du navigateur (« Se souvenir de moi »
   *   décoché, site seulement). Sans valeur : le jeton reste là où était le précédent,
   *   pour qu'un renouvellement garde le choix fait à la connexion.
   */
  set(token: string, persistent?: boolean): Promise<void>;
  clear(): Promise<void>;
}

/**
 * Petit stockage local à cette machine (non synchronisé). Réservé au cache
 * météo, seule exception au « zéro cache » (ADR 0003).
 */
export interface LocalCache {
  get(key: string): Promise<unknown>;
  set(key: string, value: unknown): Promise<void>;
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
  /**
   * Icône d'un site pour les raccourcis. L'extension passe par l'API interne
   * de Chrome (permission `favicon`, sans requête externe) ; le site web
   * demande `/favicon.ico` au site lui-même. En cas d'échec, l'initiale est affichée.
   */
  faviconUrl(pageUrl: string): string;
  /** `localStorage` (site) ou `chrome.storage.local` (extension). */
  readonly localCache: LocalCache;
}

const REFRESH_TOKEN_KEY = 'scope.refresh-token';

/**
 * Site web : redirection pleine page, refresh token en `localStorage` (risque XSS accepté,
 * ADR 0004), ou en `sessionStorage` si l'utilisateur ne veut pas rester connecté.
 */
export function createWebPlatform(): PlatformAdapter {
  return {
    target: 'web',
    googleRedirectUri: `${window.location.origin}${window.location.pathname}`,
    openGoogleSignIn(url) {
      window.location.assign(url);
      return Promise.resolve(null);
    },
    refreshTokenStore: {
      get: () =>
        Promise.resolve(
          sessionStorage.getItem(REFRESH_TOKEN_KEY) ?? localStorage.getItem(REFRESH_TOKEN_KEY),
        ),
      set(token, persistent) {
        const keep = persistent ?? sessionStorage.getItem(REFRESH_TOKEN_KEY) === null;
        (keep ? sessionStorage : localStorage).removeItem(REFRESH_TOKEN_KEY);
        (keep ? localStorage : sessionStorage).setItem(REFRESH_TOKEN_KEY, token);
        return Promise.resolve();
      },
      clear() {
        localStorage.removeItem(REFRESH_TOKEN_KEY);
        sessionStorage.removeItem(REFRESH_TOKEN_KEY);
        return Promise.resolve();
      },
    },
    faviconUrl(pageUrl) {
      try {
        return new URL('/favicon.ico', pageUrl).toString();
      } catch {
        return '';
      }
    },
    localCache: {
      get(key) {
        try {
          const raw = localStorage.getItem(key);
          return Promise.resolve(raw === null ? null : (JSON.parse(raw) as unknown));
        } catch {
          return Promise.resolve(null);
        }
      },
      set(key, value) {
        localStorage.setItem(key, JSON.stringify(value));
        return Promise.resolve();
      },
    },
  };
}

/**
 * Extension Chrome : fenêtre `chrome.identity`, refresh token en `chrome.storage.local`.
 * La page Nouvel onglet reste toujours connectée : `persistent` est ignoré.
 */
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
    faviconUrl(pageUrl) {
      const url = new URL(`chrome-extension://${chrome.runtime.id}/_favicon/`);
      url.searchParams.set('pageUrl', pageUrl);
      url.searchParams.set('size', '32');
      return url.toString();
    },
    localCache: {
      async get(key) {
        const items = await chrome.storage.local.get(key);
        return items[key] ?? null;
      },
      set: (key, value) => chrome.storage.local.set({ [key]: value }),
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
