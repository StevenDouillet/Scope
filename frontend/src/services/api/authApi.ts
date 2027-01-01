import type { Locale } from '@/i18n';
import type { Theme, ThemeStyles } from '@/theme';
import type { ThemeStyle } from '@/theme/style';
import { http } from './httpClient';

/** Jetons délivrés par le backend (connexion, liens reçus par e-mail, renouvellement). */
export interface TokenResponse {
  accessToken: string;
  tokenType: 'Bearer';
  accessTokenExpiresAt: string;
  refreshToken: string;
  refreshTokenExpiresAt: string;
}

/** Profil de l'utilisateur connecté (`GET /me`). */
export interface MeResponse {
  id: string;
  email: string;
  /** Prénom fourni par Google. */
  firstName: string | null;
  /** Nom du message d'accueil choisi dans les réglages ; absent par défaut. */
  displayName: string | null;
  /** Langue de l'interface enregistrée sur le compte. */
  language: Locale;
  /** Thème de l'interface enregistré sur le compte. */
  theme: Theme;
  /** Retouches de l'utilisateur, par thème. */
  themeStyles: ThemeStyles;
}

/** Réglages modifiables depuis la page Réglages (`PUT /me/settings`). */
export interface UserSettings {
  /** Vide pour n'afficher que la formule d'accueil. */
  displayName: string;
  language: Locale;
  theme: Theme;
}

/**
 * Appels HTTP de l'authentification (ADR 0004).
 *
 * Les routes `/auth/*` sont publiques : un 401 y signifie « connexion refusée »
 * et ne déclenche jamais de renouvellement automatique.
 */
/** Moyens de connexion ouverts, d'après le backend. */
export interface SignInOptions {
  /** Connexion Google configurée côté serveur. */
  google: boolean;
  /** Inscription et connexion par e-mail et mot de passe ouvertes (réglage en base). */
  password: boolean;
}

export const authApi = {
  /** Moyens de connexion ouverts (route publique). */
  options: () => http.get<SignInOptions>('/auth/options'),

  /** Échange un ID token Google (et son nonce) contre les jetons de Scope. */
  loginWithGoogle: (idToken: string, nonce: string) =>
    http.post<TokenResponse>('/auth/google', { idToken, nonce }),

  /**
   * Crée un compte avec un e-mail et un mot de passe ; un lien de confirmation est
   * envoyé. Réponse identique que l'adresse ait déjà un compte ou non.
   */
  register: (email: string, password: string, language: Locale) =>
    http.post<undefined>('/auth/register', { email, password, language }),

  /** Connexion par e-mail et mot de passe. */
  loginWithPassword: (email: string, password: string) =>
    http.post<TokenResponse>('/auth/login', { email, password }),

  /** Confirme l'adresse avec le jeton du lien reçu et ouvre une session. */
  verifyEmail: (token: string) => http.post<TokenResponse>('/auth/verify-email', { token }),

  /** Renvoie le lien de confirmation (sans dire si l'adresse a un compte). */
  resendVerification: (email: string) =>
    http.post<undefined>('/auth/resend-verification', { email }),

  /** Envoie un lien de réinitialisation (sans dire si l'adresse a un compte). */
  forgotPassword: (email: string) => http.post<undefined>('/auth/forgot-password', { email }),

  /** Choisit un nouveau mot de passe avec le jeton du lien reçu et ouvre une session. */
  resetPassword: (token: string, password: string) =>
    http.post<TokenResponse>('/auth/reset-password', { token, password }),

  /** Renouvelle la paire de jetons ; l'ancien refresh token devient inutilisable. */
  refresh: (refreshToken: string) => http.post<TokenResponse>('/auth/refresh', { refreshToken }),

  /** Révoque le refresh token côté serveur. */
  logout: (refreshToken: string) => http.post<undefined>('/auth/logout', { refreshToken }),

  /** Profil de l'utilisateur du jeton d'accès courant. */
  me: () => http.get<MeResponse>('/me'),

  /** Enregistre nom affiché et langue ; renvoie le profil à jour. */
  updateSettings: (settings: UserSettings) => http.put<MeResponse>('/me/settings', settings),

  /** Remplace les retouches d'un thème, pour cet utilisateur seul ; renvoie le profil à jour. */
  customizeTheme: (theme: Theme, style: ThemeStyle) =>
    http.put<MeResponse>(`/me/themes/${theme}`, style),
};
