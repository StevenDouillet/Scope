import { defineStore } from 'pinia';
import { computed, ref } from 'vue';
import {
  buildGoogleSignInUrl,
  createRandomToken,
  parseGoogleSignInFragment,
} from '@/features/auth/googleSignIn';
import { setLocale, t } from '@/i18n';
import { platform } from '@/platform/platformAdapter';
import { ApiError } from '@/services/api/apiError';
import {
  authApi,
  type MeResponse,
  type TokenResponse,
  type UserSettings,
} from '@/services/api/authApi';
import { setAccessTokenProvider, setUnauthorizedHandler } from '@/services/api/httpClient';
import { setTheme, type Theme } from '@/theme';
import type { ThemeStyle } from '@/theme/style';

/** Clé de session navigateur gardant nonce et state pendant la redirection vers Google. */
export const PENDING_SIGN_IN_KEY = 'scope.pending-sign-in';

/** État de la session : inconnu tant que la restauration n'est pas terminée. */
export type SessionStatus = 'unknown' | 'authenticated' | 'anonymous';

interface PendingSignIn {
  nonce: string;
  state: string;
}

/** Verrou partagé par tous les onglets d'une même origine (site, ou pages de l'extension). */
const REFRESH_LOCK = 'scope.refresh-token';

/**
 * Exécute le renouvellement sous un verrou commun à tous les onglets.
 *
 * Un refresh token ne sert qu'une fois, et en présenter un déjà utilisé ferme toutes
 * les sessions (vol présumé). Sans verrou, plusieurs onglets réveillés en même temps
 * (sortie de veille, plusieurs Nouvel onglet ouverts) enverraient le même jeton. Sous
 * le verrou, chaque onglet relit le jeton stocké, déjà remplacé par le précédent.
 * Sans Web Locks (navigateur ancien, tests), la tâche s'exécute directement.
 */
async function withRefreshLock(task: () => Promise<boolean>): Promise<boolean> {
  if (typeof navigator === 'undefined' || !('locks' in navigator)) return task();
  return await navigator.locks.request(REFRESH_LOCK, task);
}

/** Client OAuth Google, public par nature (intégré au bundle). */
const googleClientId = import.meta.env.VITE_GOOGLE_CLIENT_ID ?? '';

/**
 * Session de l'utilisateur (état global de l'application, ADR 0004).
 *
 * - Le **jeton d'accès** reste en mémoire : il n'est jamais écrit sur disque.
 * - Le **refresh token** est confié au stockage de la plateforme (site ou extension).
 * - Le client HTTP est branché sur cette session : il y lit le jeton d'accès et lui
 *   demande un renouvellement sur un 401. Les renouvellements simultanés sont
 *   regroupés en un seul appel, car un refresh token ne sert qu'une fois.
 *
 * Le profil (`user`) porte aussi les réglages de l'utilisateur (nom affiché,
 * langue, thème) : langue et thème sont appliqués dès que le profil est connu.
 */
export const useSessionStore = defineStore('session', () => {
  const status = ref<SessionStatus>('unknown');
  const user = ref<MeResponse | null>(null);
  const error = ref<string | null>(null);
  const isGoogleConfigured = googleClientId !== '';

  let accessToken: string | null = null;
  let refreshInFlight: Promise<boolean> | null = null;
  /**
   * Incrémenté à chaque fin de session : un renouvellement lancé avant une
   * déconnexion ne doit pas réenregistrer de jeton une fois la session terminée.
   */
  let sessionGeneration = 0;
  let resolveReady: () => void = () => undefined;
  /** Résolue quand la session initiale est connue (connectée ou non). */
  const ready = new Promise<void>((resolve) => {
    resolveReady = resolve;
  });

  const firstName = computed(() => user.value?.firstName ?? null);
  /** Nom du message d'accueil ; `null` tant que l'utilisateur n'en a pas choisi. */
  const displayName = computed(() => user.value?.displayName ?? null);

  function applyProfile(profile: MeResponse): void {
    user.value = profile;
    setLocale(profile.language);
    setTheme(profile.theme, profile.themeStyles);
  }

  setAccessTokenProvider(() => accessToken);
  setUnauthorizedHandler(() => refreshAccessToken());

  async function applyTokens(tokens: TokenResponse, persistent?: boolean): Promise<void> {
    accessToken = tokens.accessToken;
    await platform().refreshTokenStore.set(tokens.refreshToken, persistent);
  }

  async function loadProfile(): Promise<void> {
    applyProfile(await authApi.me());
    status.value = 'authenticated';
    error.value = null;
  }

  async function clearSession(): Promise<void> {
    sessionGeneration += 1;
    accessToken = null;
    user.value = null;
    status.value = 'anonymous';
    await platform().refreshTokenStore.clear();
  }

  /**
   * Renouvelle le jeton d'accès avec le refresh token stocké.
   * Un seul renouvellement à la fois dans l'onglet (les appels concurrents partagent son
   * résultat) et entre onglets (verrou {@link withRefreshLock}).
   *
   * @returns `true` si un nouveau jeton est disponible, `false` si la session est perdue.
   */
  function refreshAccessToken(): Promise<boolean> {
    refreshInFlight ??= withRefreshLock(async () => {
      try {
        const generation = sessionGeneration;
        const refreshToken = await platform().refreshTokenStore.get();
        if (!refreshToken) {
          await clearSession();
          return false;
        }
        const tokens = await authApi.refresh(refreshToken);
        // Déconnexion pendant le renouvellement : on n'en garde rien.
        if (generation !== sessionGeneration) return false;
        await applyTokens(tokens);
        return true;
      } catch (e) {
        // Serveur injoignable : on garde le refresh token pour réessayer plus tard.
        if (e instanceof ApiError && e.isNetworkError) {
          accessToken = null;
          return false;
        }
        await clearSession();
        return false;
      } finally {
        refreshInFlight = null;
      }
    });
    return refreshInFlight;
  }

  /**
   * Termine une connexion Google à partir du fragment de retour.
   * Vérifie le `state`, puis échange l'ID token et le nonce contre les jetons de Scope.
   */
  async function completeSignIn(fragment: string): Promise<void> {
    const result = parseGoogleSignInFragment(fragment);
    const raw = sessionStorage.getItem(PENDING_SIGN_IN_KEY);
    sessionStorage.removeItem(PENDING_SIGN_IN_KEY);
    const pending = raw ? (JSON.parse(raw) as PendingSignIn) : null;

    if (!result || result.kind === 'error') {
      status.value = 'anonymous';
      error.value = result?.error === 'access_denied' ? null : t('auth.googleFailed');
      return;
    }
    if (!pending || pending.state !== result.state) {
      status.value = 'anonymous';
      error.value = t('auth.expired');
      return;
    }
    try {
      await applyTokens(await authApi.loginWithGoogle(result.idToken, pending.nonce), true);
      await loadProfile();
    } catch (e) {
      await clearSession();
      error.value = e instanceof ApiError ? e.message : t('auth.failed');
    }
  }

  /**
   * Détermine la session au démarrage : retour de Google (site) ou refresh token stocké.
   *
   * @param redirectFragment - Fragment capturé au chargement par `pendingRedirect.ts`.
   */
  async function initialize(redirectFragment: string | null): Promise<void> {
    try {
      if (redirectFragment) {
        await completeSignIn(redirectFragment);
      } else if (await refreshAccessToken()) {
        await loadProfile();
      } else {
        status.value = 'anonymous';
      }
    } catch {
      status.value = 'anonymous';
    } finally {
      resolveReady();
    }
  }

  /** Ouvre la connexion Google (redirection pour le site, fenêtre pour l'extension). */
  async function signInWithGoogle(): Promise<void> {
    if (!isGoogleConfigured) return;
    error.value = null;
    const pending: PendingSignIn = { nonce: createRandomToken(), state: createRandomToken() };
    sessionStorage.setItem(PENDING_SIGN_IN_KEY, JSON.stringify(pending));
    const adapter = platform();
    const url = buildGoogleSignInUrl({
      clientId: googleClientId,
      redirectUri: adapter.googleRedirectUri,
      ...pending,
    });
    try {
      const fragment = await adapter.openGoogleSignIn(url);
      if (fragment !== null) await completeSignIn(fragment);
    } catch {
      // Fenêtre fermée par l'utilisateur (extension) : rien à signaler.
      sessionStorage.removeItem(PENDING_SIGN_IN_KEY);
    }
  }

  /**
   * Ouvre la session avec des jetons obtenus hors de Google : connexion par mot de
   * passe, lien de confirmation ou de réinitialisation reçu par e-mail.
   *
   * @param tokens - Jetons délivrés par le backend.
   * @param persistent - `false` pour oublier la session à la fermeture du navigateur.
   */
  async function startSession(tokens: TokenResponse, persistent = true): Promise<void> {
    sessionGeneration += 1;
    error.value = null;
    await applyTokens(tokens, persistent);
    await loadProfile();
  }

  /**
   * Connexion par e-mail et mot de passe. L'erreur du backend (identifiants
   * invalides, adresse non confirmée, compte bloqué…) est propagée à la page.
   *
   * @param remember - « Se souvenir de moi » : garder la session après fermeture du navigateur.
   */
  async function signInWithPassword(
    email: string,
    password: string,
    remember: boolean,
  ): Promise<void> {
    await startSession(await authApi.loginWithPassword(email.trim(), password), remember);
  }

  /**
   * Enregistre les réglages sur le compte puis les applique (langue et thème compris).
   * L'erreur éventuelle est propagée à la page Réglages.
   */
  async function updateSettings(settings: UserSettings): Promise<void> {
    applyProfile(await authApi.updateSettings(settings));
  }

  /** Enregistre les retouches d'un thème sur le compte, puis les applique. */
  async function customizeTheme(theme: Theme, style: ThemeStyle): Promise<void> {
    applyProfile(await authApi.customizeTheme(theme, style));
  }

  /** Révoque le refresh token côté serveur (au mieux) et oublie la session locale. */
  async function signOut(): Promise<void> {
    const refreshToken = await platform().refreshTokenStore.get();
    if (refreshToken) await authApi.logout(refreshToken).catch(() => undefined);
    await clearSession();
  }

  return {
    status,
    user,
    error,
    firstName,
    displayName,
    ready,
    isGoogleConfigured,
    initialize,
    signInWithGoogle,
    signInWithPassword,
    startSession,
    completeSignIn,
    refreshAccessToken,
    updateSettings,
    customizeTheme,
    signOut,
  };
});
