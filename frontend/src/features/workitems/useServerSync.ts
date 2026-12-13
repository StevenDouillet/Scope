import { t } from '@/i18n';
import { useToastStore } from '@/stores/toast';

/** Message affiché quand une modification n'a pas pu être enregistrée. */
export const saveErrorMessage = (): string => t('common.saveError');

/**
 * Enregistrement d'une action de page : l'écran a déjà été mis à jour, on
 * appelle l'API puis on recharge l'état du serveur. En cas d'échec, le
 * rechargement rétablit l'état réel et un message est affiché.
 *
 * @param reload relit les données de la page depuis le serveur
 */
export function useServerSync(reload: () => Promise<void>) {
  const toast = useToastStore();

  /** @returns vrai si l'appel a réussi */
  async function persist(call: () => Promise<unknown>): Promise<boolean> {
    let saved = true;
    try {
      await call();
    } catch {
      saved = false;
      toast.notify(saveErrorMessage());
    }
    await reload().catch(() => undefined);
    return saved;
  }

  return { persist };
}
