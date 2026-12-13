import { onScopeDispose, shallowRef, type ShallowRef } from 'vue';

/**
 * Heure courante, rafraîchie à intervalle régulier tant que le composant vit.
 *
 * @param intervalMs - Période de rafraîchissement (1 s par défaut, comme l'horloge existante).
 */
export function useNow(intervalMs = 1000): ShallowRef<Date> {
  const now = shallowRef(new Date());
  const id = setInterval(() => {
    now.value = new Date();
  }, intervalMs);
  onScopeDispose(() => {
    clearInterval(id);
  });
  return now;
}
