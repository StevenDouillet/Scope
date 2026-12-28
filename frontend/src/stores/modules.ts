import { defineStore } from 'pinia';
import { ref } from 'vue';
import { modulesApi, type ModuleId, type ModuleState } from '@/services/api/modulesApi';
import { useSessionStore } from './session';

/**
 * Modules désactivés par l'utilisateur. Global : le menu, le garde de navigation, les
 * raccourcis clavier et la vue d'ensemble en dépendent.
 *
 * Tout est activé tant que l'état n'est pas connu ou n'a pas pu être lu : une panne ne doit
 * masquer aucune page.
 */
export const useModulesStore = defineStore('modules', () => {
  const session = useSessionStore();
  const disabled = ref<ReadonlySet<ModuleId>>(new Set());
  /** Compte dont l'état est chargé : un autre utilisateur ne garde pas les choix du précédent. */
  let loadedFor: string | null = null;
  let loading: Promise<void> | null = null;

  function apply(states: readonly ModuleState[]): void {
    disabled.value = new Set(states.filter((state) => !state.enabled).map((state) => state.id));
  }

  const isEnabled = (id: ModuleId): boolean => !disabled.value.has(id);

  /** Lit l'état une seule fois par session ; réessaie à la navigation suivante après un échec. */
  async function ensureLoaded(): Promise<void> {
    const userId = session.user?.id ?? null;
    if (userId === null || userId === loadedFor) return;
    loading ??= (async () => {
      try {
        apply(await modulesApi.list());
        loadedFor = userId;
      } catch {
        disabled.value = new Set();
      } finally {
        loading = null;
      }
    })();
    await loading;
  }

  /** Active ou désactive un module. L'erreur éventuelle est propagée à la page Réglages. */
  async function setEnabled(id: ModuleId, enabled: boolean): Promise<void> {
    apply(await modulesApi.setEnabled(id, enabled));
  }

  return { disabled, isEnabled, ensureLoaded, setEnabled };
});
