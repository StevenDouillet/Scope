import { http } from './httpClient';

/** Jetons délivrés par le backend (`POST /auth/google` et `/auth/refresh`). */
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
  firstName: string | null;
}

/**
 * Appels HTTP de l'authentification (ADR 0004).
 *
 * Les routes `/auth/*` sont publiques : un 401 y signifie « connexion refusée »
 * et ne déclenche jamais de renouvellement automatique.
 */
export const authApi = {
  /** Échange un ID token Google (et son nonce) contre les jetons de Scope. */
  loginWithGoogle: (idToken: string, nonce: string) =>
    http.post<TokenResponse>('/auth/google', { idToken, nonce }),

  /** Renouvelle la paire de jetons ; l'ancien refresh token devient inutilisable. */
  refresh: (refreshToken: string) => http.post<TokenResponse>('/auth/refresh', { refreshToken }),

  /** Révoque le refresh token côté serveur. */
  logout: (refreshToken: string) => http.post<undefined>('/auth/logout', { refreshToken }),

  /** Profil de l'utilisateur du jeton d'accès courant. */
  me: () => http.get<MeResponse>('/me'),
};
