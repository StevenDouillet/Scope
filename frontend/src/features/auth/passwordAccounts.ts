import { authApi } from '@/services/api/authApi';

/**
 * Demande au backend si les comptes par e-mail et mot de passe sont ouverts.
 *
 * Relu à chaque appel (pas de cache) : le réglage se change en base. Si la question
 * échoue (réseau, ancien backend), le formulaire reste proposé : le backend refuse
 * de toute façon les opérations fermées.
 */
export async function passwordAccountsEnabled(): Promise<boolean> {
  try {
    return (await authApi.options()).password;
  } catch {
    return true;
  }
}
