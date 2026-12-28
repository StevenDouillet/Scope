import { networkError, toApiError } from './apiError';

/** Méthodes HTTP utilisées par l'API. */
export type HttpMethod = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';

/** Options d'une requête vers l'API. */
export interface RequestOptions {
  /** Corps sérialisé en JSON, ou formulaire (`FormData`) pour envoyer un fichier. */
  body?: unknown;
  /** Paramètres de requête ; les valeurs `undefined` sont ignorées. */
  query?: Record<string, string | number | boolean | undefined>;
  /** Permet d'annuler la requête (changement de page, saisie rapide…). */
  signal?: AbortSignal;
}

/**
 * Fournit le jeton d'accès courant, ou `null` si l'utilisateur n'est pas connecté.
 * Branché par le module d'authentification en phase 2.
 */
export type AccessTokenProvider = () => string | null;

let accessTokenProvider: AccessTokenProvider = () => null;

/** Enregistre la source du jeton envoyé dans l'en-tête `Authorization`. */
export function setAccessTokenProvider(provider: AccessTokenProvider): void {
  accessTokenProvider = provider;
}

/**
 * Tente d'obtenir un nouveau jeton d'accès après un 401.
 * Renvoie `true` si la requête peut être rejouée.
 */
export type UnauthorizedHandler = () => Promise<boolean>;

let unauthorizedHandler: UnauthorizedHandler | null = null;

/** Enregistre la fonction de renouvellement appelée sur un 401 (branchée par la session). */
export function setUnauthorizedHandler(handler: UnauthorizedHandler | null): void {
  unauthorizedHandler = handler;
}

/** Routes publiques d'authentification : un 401 y est une réponse métier, jamais rejouée. */
const isAuthPath = (path: string) => path.startsWith('/auth/');

/**
 * URL de base de l'API. Vide en développement : le serveur Vite redirige `/api`
 * vers le backend. Renseignée par `VITE_API_BASE_URL` pour l'extension et la prod.
 */
const baseUrl = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '');

function buildUrl(path: string, query?: RequestOptions['query']): string {
  const url = `${baseUrl}/api/v1${path}`;
  if (!query) return url;
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined) params.set(key, String(value));
  }
  const search = params.toString();
  return search ? `${url}?${search}` : url;
}

/**
 * Envoie une requête à l'API REST de Scope et renvoie le corps JSON décodé.
 *
 * Point d'entrée unique de toutes les communications HTTP du frontend :
 * - préfixe `/api/v1` et URL de base configurable ;
 * - sérialisation JSON du corps ;
 * - ajout du jeton `Authorization: Bearer` quand il existe, sauf sur `/auth/*` ;
 * - sur un 401 hors `/auth/*` : un seul renouvellement du jeton puis une seule
 *   nouvelle tentative ;
 * - normalisation de tout échec en {@link ApiError}.
 *
 * Aucune réponse n'est mise en cache : chaque appel interroge le backend.
 *
 * @param method - Méthode HTTP.
 * @param path - Chemin relatif à `/api/v1`, commençant par `/`.
 * @param options - Corps, paramètres et signal d'annulation.
 * @returns Le corps JSON typé, ou `undefined` pour une réponse 204 ou 202 (sans corps).
 * @throws ApiError Si la réponse n'est pas un succès ou si le serveur est injoignable.
 *   Une annulation via `signal` propage l'`AbortError` d'origine.
 */
export async function request<T>(
  method: HttpMethod,
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const response = await sendAuthorized(method, path, options);
  if (response.status === 204 || response.status === 202) return undefined as T;
  return (await response.json()) as T;
}

/** Envoie la requête, la rejoue une fois après un 401, et lève une {@link ApiError} en échec. */
async function sendAuthorized(
  method: HttpMethod,
  path: string,
  options: RequestOptions,
): Promise<Response> {
  let response = await send(method, path, options);
  if (response.status === 401 && unauthorizedHandler && !isAuthPath(path)) {
    if (await unauthorizedHandler()) response = await send(method, path, options);
  }
  if (!response.ok) throw await toApiError(response);
  return response;
}

async function send(method: HttpMethod, path: string, options: RequestOptions): Promise<Response> {
  const headers = new Headers({ Accept: 'application/json' });
  // Les routes d'authentification n'en ont pas besoin, et un jeton expiré y ferait
  // refuser le renouvellement.
  const token = isAuthPath(path) ? null : accessTokenProvider();
  if (token) headers.set('Authorization', `Bearer ${token}`);
  const { body } = options;
  // Un formulaire fixe lui-même son type, avec le séparateur de ses parties.
  const isForm = body instanceof FormData;
  if (body !== undefined && !isForm) headers.set('Content-Type', 'application/json');

  try {
    return await fetch(buildUrl(path, options.query), {
      method,
      headers,
      body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
      signal: options.signal,
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    throw networkError();
  }
}

/** Raccourcis typés pour chaque méthode HTTP. */
export const http = {
  get: <T>(path: string, options?: Omit<RequestOptions, 'body'>) =>
    request<T>('GET', path, options),
  /** Contenu binaire d'un fichier. */
  getBlob: async (path: string, options: Omit<RequestOptions, 'body'> = {}) =>
    (await sendAuthorized('GET', path, options)).blob(),
  post: <T>(path: string, body?: unknown, options?: RequestOptions) =>
    request<T>('POST', path, { ...options, body }),
  put: <T>(path: string, body?: unknown, options?: RequestOptions) =>
    request<T>('PUT', path, { ...options, body }),
  patch: <T>(path: string, body?: unknown, options?: RequestOptions) =>
    request<T>('PATCH', path, { ...options, body }),
  delete: <T = void>(path: string, options?: RequestOptions) => request<T>('DELETE', path, options),
};

/**
 * GET JSON vers un service externe public, sans jeton ni cookie, avec délai
 * d'expiration. Réservé à ce qui doit rester côté navigateur : la position par
 * adresse IP, qui doit voir l'adresse de l'utilisateur et non celle du serveur.
 *
 * @throws Error si la réponse n'est pas un succès, si le délai est dépassé
 *   ou si le service est injoignable.
 */
export async function getExternalJson<T>(url: string | URL, timeoutMs = 8000): Promise<T> {
  const response = await fetch(url, {
    signal: AbortSignal.timeout(timeoutMs),
    credentials: 'omit',
    referrerPolicy: 'no-referrer',
  });
  if (!response.ok) throw new Error(`HTTP ${String(response.status)}`);
  return (await response.json()) as T;
}
