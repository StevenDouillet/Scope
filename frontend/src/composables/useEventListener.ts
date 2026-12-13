import { onBeforeUnmount, onMounted } from 'vue';

/**
 * Ajoute un écouteur d'événement au montage du composant et le retire au
 * démontage, pour éviter les fuites d'écouteurs entre deux pages.
 *
 * @param target - Cible de l'écoute (souvent `window` ou `document`).
 * @param type - Nom de l'événement.
 * @param listener - Fonction appelée à chaque événement.
 */
export function useEventListener<K extends keyof WindowEventMap>(
  target: Window,
  type: K,
  listener: (event: WindowEventMap[K]) => void,
): void {
  onMounted(() => {
    target.addEventListener(type, listener);
  });
  onBeforeUnmount(() => {
    target.removeEventListener(type, listener);
  });
}
