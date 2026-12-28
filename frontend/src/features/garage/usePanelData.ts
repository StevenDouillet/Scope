import { ref, shallowRef, watch } from 'vue';

/**
 * Données d'un panneau, relues chaque fois que `source` change (véhicule, filtre, révision de
 * la page). Les anciennes données restent affichées pendant la lecture ; une réponse dépassée
 * par une lecture plus récente est ignorée.
 */
export function usePanelData<T>(load: () => Promise<T>, source: () => readonly unknown[]) {
  const data = shallowRef<T | null>(null);
  const failed = ref(false);
  let latest = 0;

  async function reload(): Promise<void> {
    const call = ++latest;
    try {
      const next = await load();
      if (call !== latest) return;
      data.value = next;
      failed.value = false;
    } catch {
      if (call === latest) failed.value = true;
    }
  }

  watch(source, () => void reload(), { immediate: true });
  return { data, failed, reload };
}
