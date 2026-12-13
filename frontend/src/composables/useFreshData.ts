import { onBeforeUnmount, onMounted } from 'vue';

/**
 * Charge les données à l'affichage du composant, puis les recharge chaque fois
 * que l'onglet redevient visible (retour sur un nouvel onglet ouvert plus tôt,
 * modification faite sur un autre PC). Le serveur reste la seule source de
 * vérité : pas de temps réel, pas de cache (FEATURE_MATRIX F-29).
 *
 * @param load - Chargement complet ; il gère lui-même ses erreurs.
 */
export function useFreshData(load: () => Promise<void>): void {
  function onVisibilityChange(): void {
    if (document.visibilityState === 'visible') void load();
  }

  onMounted(() => {
    void load();
    document.addEventListener('visibilitychange', onVisibilityChange);
  });
  onBeforeUnmount(() => {
    document.removeEventListener('visibilitychange', onVisibilityChange);
  });
}
