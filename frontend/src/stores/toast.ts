import { defineStore } from 'pinia';
import { ref } from 'vue';

/** Durée d'affichage d'un message, identique à l'application existante. */
export const TOAST_DURATION_MS = 2600;

/**
 * Message éphémère affiché en bas à droite (« Modifications enregistrées »).
 * Global car déclenché par des composants éloignés du point d'affichage.
 */
export const useToastStore = defineStore('toast', () => {
  const message = ref<string | null>(null);
  let timer: ReturnType<typeof setTimeout> | undefined;

  /** Affiche un message et le masque après {@link TOAST_DURATION_MS}. */
  function notify(text: string): void {
    message.value = text;
    clearTimeout(timer);
    timer = setTimeout(() => {
      message.value = null;
    }, TOAST_DURATION_MS);
  }

  return { message, notify };
});
