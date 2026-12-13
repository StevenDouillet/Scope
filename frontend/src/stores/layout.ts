import { defineStore } from 'pinia';
import { ref } from 'vue';

/** Clé de stockage de la préférence (propre à l'appareil, ADR / audit D8). */
export const SIDEBAR_STORAGE_KEY = 'scope.sidebar-collapsed';
/** Clé utilisée par l'ancienne extension Homebase, lue une seule fois pour reprendre la préférence. */
export const LEGACY_SIDEBAR_STORAGE_KEY = 'hb_sidebar_collapsed';

function readCollapsed(): boolean {
  try {
    const value =
      localStorage.getItem(SIDEBAR_STORAGE_KEY) ?? localStorage.getItem(LEGACY_SIDEBAR_STORAGE_KEY);
    return value === '1';
  } catch {
    return false;
  }
}

/**
 * État global de la mise en page.
 *
 * - la préférence « barre latérale repliée », lue par la barre, le raccourci
 *   clavier `B` et le contenu ; enregistrée dans le `localStorage` de l'appareil,
 *   non synchronisée avec le backend ;
 * - la demande de focus du champ « Nouvelle tâche… » (raccourci `T`) et de la
 *   recherche (raccourci `/`), consommées par le champ quand il est affiché.
 */
export const useLayoutStore = defineStore('layout', () => {
  const sidebarCollapsed = ref(readCollapsed());

  /** Replie ou déplie la barre latérale et mémorise le choix sur cet appareil. */
  function toggleSidebar(): void {
    sidebarCollapsed.value = !sidebarCollapsed.value;
    try {
      localStorage.setItem(SIDEBAR_STORAGE_KEY, sidebarCollapsed.value ? '1' : '0');
    } catch {
      // Stockage indisponible (navigation privée stricte) : la préférence reste en mémoire.
    }
  }

  /** Vrai tant que le champ de saisie de tâche n'a pas pris le focus demandé. */
  const taskInputFocusPending = ref(false);

  function requestTaskInputFocus(): void {
    taskInputFocusPending.value = true;
  }

  /** Vrai tant que la barre de recherche n'a pas pris le focus demandé. */
  const searchFocusPending = ref(false);

  function requestSearchFocus(): void {
    searchFocusPending.value = true;
  }

  return {
    sidebarCollapsed,
    toggleSidebar,
    taskInputFocusPending,
    requestTaskInputFocus,
    searchFocusPending,
    requestSearchFocus,
  };
});
