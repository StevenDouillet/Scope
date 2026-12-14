import { describe, expect, it } from 'vitest';
import { ApiError } from '@/services/api/apiError';
import { authErrorMessage, isPlausibleEmail, problemCode } from './authErrors';
import { problem } from './authPageTestUtils';

describe('erreurs des pages de compte', () => {
  it('lit le code du problème renvoyé par le serveur', () => {
    expect(problemCode(problem(429, 'account-locked'))).toBe('account-locked');
    expect(problemCode(new ApiError({ status: 500, title: 'Erreur' }))).toBeNull();
    expect(problemCode(new Error('autre'))).toBeNull();
  });

  it('traduit chaque problème connu', () => {
    expect(authErrorMessage(problem(429, 'account-locked'))).toBe(
      'Trop de tentatives. Réessaie dans 15 minutes ou réinitialise ton mot de passe.',
    );
    expect(authErrorMessage(problem(400, 'weak-password'))).toBe(
      "Choisis un mot de passe d'au moins 10 caractères.",
    );
  });

  it('signale une adresse refusée par la validation du serveur', () => {
    const error = new ApiError({
      status: 400,
      title: 'Bad Request',
      errors: [{ field: 'email', message: 'invalide' }],
    });

    expect(authErrorMessage(error)).toBe('Saisis une adresse e-mail valide.');
  });

  it('retombe sur un message générique', () => {
    expect(authErrorMessage(new ApiError({ status: 500, title: 'Erreur' }))).toBe(
      'La connexion a échoué.',
    );
  });

  it('reconnaît une adresse plausible', () => {
    expect(isPlausibleEmail(' steven@example.com ')).toBe(true);
    expect(isPlausibleEmail('steven@example')).toBe(false);
    expect(isPlausibleEmail('steven example.com')).toBe(false);
  });
});
