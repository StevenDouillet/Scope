import { t } from '@/i18n';

/** Erreur de champ renvoyée par le backend lors d'une validation (`errors[]`). */
export interface FieldError {
  field: string;
  message: string;
}

/**
 * Corps d'erreur standard du backend, au format ProblemDetail (RFC 9457).
 * Seuls `status` et `title` sont garantis ; les autres champs sont facultatifs.
 */
export interface ProblemDetail {
  type?: string;
  title: string;
  status: number;
  detail?: string;
  errors?: FieldError[];
}

/**
 * Erreur levée par le client HTTP pour toute réponse non réussie ou toute
 * panne réseau.
 *
 * Elle normalise les différentes formes d'échec en un objet unique que les
 * composants peuvent afficher sans connaître le détail du transport :
 * - `status` : code HTTP, ou `0` si le serveur n'a pas pu être joint ;
 * - `message` : texte lisible, issu du `detail` du backend quand il existe ;
 * - `fieldErrors` : erreurs de validation par champ, le cas échéant.
 */
export class ApiError extends Error {
  readonly status: number;
  readonly title: string;
  /**
   * Type stable du problème (`urn:scope:problem:…`) quand le backend en fournit un :
   * l'interface s'en sert pour afficher son propre texte, traduit.
   */
  readonly type: string | null;
  readonly fieldErrors: readonly FieldError[];

  constructor(problem: ProblemDetail) {
    super(problem.detail ?? problem.title);
    this.name = 'ApiError';
    this.status = problem.status;
    this.title = problem.title;
    this.type = problem.type && problem.type !== 'about:blank' ? problem.type : null;
    this.fieldErrors = problem.errors ?? [];
  }

  /** Vrai si le serveur n'a pas répondu (réseau coupé, backend arrêté). */
  get isNetworkError(): boolean {
    return this.status === 0;
  }

  /** Vrai si l'utilisateur doit se (re)connecter. */
  get isUnauthorized(): boolean {
    return this.status === 401;
  }
}

function isProblemDetail(value: unknown): value is ProblemDetail {
  return (
    typeof value === 'object' &&
    value !== null &&
    typeof (value as { title?: unknown }).title === 'string' &&
    typeof (value as { status?: unknown }).status === 'number'
  );
}

/**
 * Construit une {@link ApiError} à partir d'une réponse HTTP en échec.
 *
 * Le corps est lu comme ProblemDetail s'il en a la forme ; sinon un problème
 * générique est construit à partir du code et du libellé HTTP, pour que
 * l'appelant reçoive toujours le même type d'erreur.
 *
 * @param response - Réponse dont `ok` vaut `false`.
 */
export async function toApiError(response: Response): Promise<ApiError> {
  let body: unknown = null;
  try {
    body = await response.json();
  } catch {
    // Corps absent ou non JSON : on retombe sur le problème générique.
  }
  if (isProblemDetail(body)) return new ApiError(body);
  return new ApiError({
    status: response.status,
    title: response.statusText || t('errors.generic'),
    detail: t('errors.httpFailed', { status: response.status }),
  });
}

/** Erreur utilisée quand le serveur n'a pas pu être joint. */
export function networkError(): ApiError {
  return new ApiError({
    status: 0,
    title: t('errors.unreachableTitle'),
    detail: t('errors.unreachable'),
  });
}
