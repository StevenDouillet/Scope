import { t } from '@/i18n';

/**
 * Formule d'accueil selon l'heure locale, reprise de l'application existante.
 *
 * - avant 5 h : « Bonne nuit » ;
 * - avant 12 h : « Bonjour » ;
 * - avant 18 h : « Bon après-midi » ;
 * - ensuite : « Bonsoir ».
 *
 * @param date - Instant de référence, interprété dans le fuseau du navigateur.
 */
export function greeting(date: Date): string {
  const hour = date.getHours();
  if (hour < 5) return t('greeting.night');
  if (hour < 12) return t('greeting.morning');
  if (hour < 18) return t('greeting.afternoon');
  return t('greeting.evening');
}
