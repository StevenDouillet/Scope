import { networkError, toApiError } from './apiError';

/** Méthodes HTTP utilisées par l'API. */
export type HttpMethod = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';

/** Options d'une requête vers l'API. */
export interface RequestOptions {
  /** Corps sérialisé en JSON. */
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
 * - ajout du jeton `Authorization: Bearer` quand il existe ;
 * - normalisation de tout échec en {@link ApiError}.
 *
 * Aucune réponse n'est mise en cache : chaque appel interroge le backend.
 *
 * @param method - Méthode HTTP.
 * @param path - Chemin relatif à `/api/v1`, commençant par `/`.
 * @param options - Corps, paramètres et signal d'annulation.
 * @returns Le corps JSON typé, ou `undefined` pour une réponse 204.
 * @throws ApiError Si la réponse n'est pas un succès ou si le serveur est injoignable.
 *   Une annulation via `signal` propage l'`AbortError` d'origine.
 */
export async function request<T>(
  method: HttpMethod,
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const headers = new Headers({ Accept: 'application/json' });
  const token = accessTokenProvider();
  if (token) headers.set('Authorization', `Bearer ${token}`);
  if (options.body !== undefined) headers.set('Content-Type', 'application/json');

  let response: Response;
  try {
    response = await fetch(buildUrl(path, options.query), {
      method,
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      signal: options.signal,
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    throw networkError();
  }

  if (!response.ok) throw await toApiError(response);
  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

/** Raccourcis typés pour chaque méthode HTTP. */
export const http = {
  get: <T>(path: string, options?: Omit<RequestOptions, 'body'>) =>
    request<T>('GET', path, options),
  post: <T>(path: string, body?: unknown, options?: RequestOptions) =>
    request<T>('POST', path, { ...options, body }),
  put: <T>(path: string, body?: unknown, options?: RequestOptions) =>
    request<T>('PUT', path, { ...options, body }),
  patch: <T>(path: string, body?: unknown, options?: RequestOptions) =>
    request<T>('PATCH', path, { ...options, body }),
  delete: <T = void>(path: string, options?: RequestOptions) => request<T>('DELETE', path, options),
};
