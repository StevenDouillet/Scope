import { useEventListener } from '@/composables/useEventListener';
import { useLayoutStore } from '@/stores/layout';
import { isTextEntry } from '@/utils/dom';

/**
 * Raccourcis clavier globaux de l'application.
 *
 * Phase 1 : seule la touche `B` (replier / déplier la barre latérale) est migrée.
 * `Alt+1..9`, `/` et `T` arriveront avec les raccourcis, la recherche et les tâches.
 *
 * Les touches simples sont ignorées pendant une saisie de texte et lorsqu'une
 * touche Ctrl ou Méta est enfoncée, pour ne pas entrer en conflit avec le
 * navigateur.
 *
 * À appeler une seule fois, dans le composant racine.
 */
export function useKeyboardShortcuts(): void {
  const layout = useLayoutStore();

  useEventListener(window, 'keydown', (event: KeyboardEvent) => {
    if (event.ctrlKey || event.metaKey || event.altKey) return;
    if (isTextEntry(document.activeElement)) return;

    if (event.key.toLowerCase() === 'b') {
      event.preventDefault();
      layout.toggleSidebar();
    }
  });
}
