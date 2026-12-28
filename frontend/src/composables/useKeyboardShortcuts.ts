import { useRouter } from 'vue-router';
import { useEventListener } from '@/composables/useEventListener';
import { useLayoutStore } from '@/stores/layout';
import { useModulesStore } from '@/stores/modules';
import { isTextEntry } from '@/utils/dom';

/** Pages qui affichent le champ « Nouvelle tâche… ». */
const PAGES_WITH_TASK_INPUT = new Set(['tasks', 'overview']);

/**
 * Raccourcis clavier globaux de l'application.
 *
 * - `B` : replier / déplier la barre latérale ;
 * - `/` : aller à la vue d'ensemble et placer le curseur dans la recherche ;
 * - `T` : aller à la page Tâches (sauf depuis la vue d'ensemble) et placer le
 *   curseur dans « Nouvelle tâche… » (si le module Tâches est activé).
 *
 * Les touches simples sont ignorées pendant une saisie de texte, quand une
 * fenêtre d'édition est ouverte et lorsqu'une touche Ctrl ou Méta est enfoncée,
 * pour ne pas entrer en conflit avec le navigateur.
 *
 * À appeler une seule fois, dans le composant racine.
 */
export function useKeyboardShortcuts(): void {
  const layout = useLayoutStore();
  const modules = useModulesStore();
  const router = useRouter();

  useEventListener(window, 'keydown', (event: KeyboardEvent) => {
    if (event.ctrlKey || event.metaKey || event.altKey) return;
    if (isTextEntry(document.activeElement)) return;
    if (document.querySelector('[role="dialog"]')) return;

    const key = event.key.toLowerCase();
    if (key === 'b') {
      event.preventDefault();
      layout.toggleSidebar();
    } else if (event.key === '/') {
      event.preventDefault();
      if (router.currentRoute.value.name !== 'overview') void router.push({ name: 'overview' });
      layout.requestSearchFocus();
    } else if (key === 't' && modules.isEnabled('TASKS')) {
      event.preventDefault();
      const current = router.currentRoute.value.name;
      if (typeof current !== 'string' || !PAGES_WITH_TASK_INPUT.has(current)) {
        void router.push({ name: 'tasks' });
      }
      layout.requestTaskInputFocus();
    }
  });
}
