import type { DeadlineSource } from '../domain/deadlines';

/** Préférence d'affichage propre à la machine (pas synchronisée). */
const SIDEBAR_KEY = 'hb_sidebar_collapsed';

function readFlag(key: string): boolean {
  try {
    return localStorage.getItem(key) === '1';
  } catch {
    return false;
  }
}

/** État d'interface partagé entre composants éloignés. */
class UiStore {
  toast = $state<string | null>(null);
  /** Incrémentés pour demander le focus d'un champ (raccourcis clavier). */
  focusSearch = $state(0);
  focusTaskInput = $state(0);
  /** Barre latérale repliée (icônes seules). Lu de façon synchrone pour éviter un saut à l'ouverture. */
  sidebarCollapsed = $state(readFlag(SIDEBAR_KEY));

  /** Carte en cours d'édition (fenêtre d'édition). */
  editing = $state<{ kind: DeadlineSource; id: string } | null>(null);

  #toastTimer: ReturnType<typeof setTimeout> | undefined;

  /** Affiche un message éphémère en bas à droite. */
  notify(message: string): void {
    this.toast = message;
    clearTimeout(this.#toastTimer);
    this.#toastTimer = setTimeout(() => (this.toast = null), 2600);
  }

  toggleSidebar(): void {
    this.sidebarCollapsed = !this.sidebarCollapsed;
    try {
      localStorage.setItem(SIDEBAR_KEY, this.sidebarCollapsed ? '1' : '0');
    } catch {
      /* stockage indisponible : l'état reste valable pour la session */
    }
  }
}

export const ui = new UiStore();
