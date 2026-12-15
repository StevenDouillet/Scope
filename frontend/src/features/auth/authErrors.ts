import { t } from '@/i18n';
import type { MessageKey } from '@/i18n';
import { ApiError } from '@/services/api/apiError';

const PROBLEM_PREFIX = 'urn:scope:problem:';

/** Texte affiché pour chaque type de problème renvoyé par l'API des comptes (ADR 0010). */
const MESSAGES: Partial<Record<string, MessageKey>> = {
  'invalid-credentials': 'auth.errors.invalidCredentials',
  'email-not-verified': 'auth.errors.emailNotVerified',
  'account-locked': 'auth.errors.accountLocked',
  'invalid-link': 'auth.errors.invalidLink',
  'weak-password': 'auth.errors.weakPassword',
  'mail-unavailable': 'auth.errors.mailUnavailable',
  'password-accounts-disabled': 'auth.errors.passwordAccountsDisabled',
};

/** Forme acceptée par l'API pour une adresse ; le serveur reste seul juge. */
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/**
 * @param email - Adresse saisie.
 * @returns Vrai si l'adresse a une forme plausible (vérification avant envoi).
 */
export function isPlausibleEmail(email: string): boolean {
  return EMAIL_PATTERN.test(email.trim());
}

/**
 * @param error - Erreur levée par un appel à l'API.
 * @returns Le code du problème (`invalid-credentials`…), ou `null`.
 */
export function problemCode(error: unknown): string | null {
  if (!(error instanceof ApiError) || !error.type?.startsWith(PROBLEM_PREFIX)) return null;
  return error.type.slice(PROBLEM_PREFIX.length);
}

/**
 * Message traduit à afficher pour une erreur des pages de compte.
 *
 * @param error - Erreur levée par un appel à l'API.
 */
export function authErrorMessage(error: unknown): string {
  const code = problemCode(error);
  const key = code === null ? undefined : MESSAGES[code];
  if (key) return t(key);
  if (error instanceof ApiError) {
    if (error.isNetworkError) return t('errors.unreachable');
    if (error.fieldErrors.some((field) => field.field === 'email'))
      return t('auth.errors.invalidEmail');
  }
  return t('auth.failed');
}
