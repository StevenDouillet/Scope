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
 * Seule la préférence « barre latérale repliée » est globale : elle est lue par
 * la barre, le raccourci clavier `B` et le contenu. Elle est enregistrée dans le
 * `localStorage` de l'appareil et n'est pas synchronisée avec le backend.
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

  return { sidebarCollapsed, toggleSidebar };
});
