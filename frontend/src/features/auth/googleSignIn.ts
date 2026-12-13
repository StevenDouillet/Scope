/** Point d'entrée OAuth 2.0 / OpenID Connect de Google. */
export const GOOGLE_AUTHORIZE_URL = 'https://accounts.google.com/o/oauth2/v2/auth';

/** Paramètres d'une demande de connexion Google. */
export interface GoogleSignInRequest {
  clientId: string;
  /** URL de retour déclarée dans la console Google (site ou `https://<id>.chromiumapp.org/`). */
  redirectUri: string;
  /** Valeur aléatoire recopiée par Google dans l'ID token ; vérifiée par le backend (anti-rejeu). */
  nonce: string;
  /** Valeur aléatoire renvoyée telle quelle ; vérifiée par le client (anti-CSRF). */
  state: string;
}

/**
 * Construit l'URL de la page de connexion Google en flux implicite `id_token`.
 *
 * Ce flux ne renvoie qu'un ID token (aucun accès aux API Google) et ne nécessite
 * aucun script Google : il fonctionne à l'identique sur le site et dans
 * l'extension MV3, qui interdit le code distant (ADR 0004 / 0005).
 *
 * @param request - Client, URL de retour, nonce et state.
 * @returns URL complète vers laquelle rediriger l'utilisateur.
 */
export function buildGoogleSignInUrl(request: GoogleSignInRequest): string {
  const params = new URLSearchParams({
    client_id: request.clientId,
    redirect_uri: request.redirectUri,
    response_type: 'id_token',
    scope: 'openid email profile',
    nonce: request.nonce,
    state: request.state,
    prompt: 'select_account',
  });
  return `${GOOGLE_AUTHORIZE_URL}?${params.toString()}`;
}

/** Résultat renvoyé par Google dans le fragment de l'URL de retour. */
export type GoogleSignInResult =
  | { kind: 'success'; idToken: string; state: string }
  | { kind: 'error'; error: string; state: string | null };

/**
 * Lit le fragment (`#id_token=…&state=…` ou `#error=…`) renvoyé par Google.
 *
 * @param fragment - Partie de l'URL après `#`, avec ou sans le `#`.
 * @returns Le résultat, ou `null` si le fragment ne vient pas de Google.
 */
export function parseGoogleSignInFragment(fragment: string): GoogleSignInResult | null {
  const params = new URLSearchParams(fragment.replace(/^#/, ''));
  const idToken = params.get('id_token');
  const state = params.get('state');
  if (idToken && state) return { kind: 'success', idToken, state };
  const error = params.get('error');
  if (error) return { kind: 'error', error, state };
  return null;
}

/**
 * Génère une valeur aléatoire de 256 bits encodée en Base64 URL,
 * utilisée pour le nonce et le state.
 */
export function createRandomToken(): string {
  const bytes = crypto.getRandomValues(new Uint8Array(32));
  let binary = '';
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}
