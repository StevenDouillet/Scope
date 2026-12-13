import { computed, ref } from 'vue';
import type { TagCount } from '@/features/workitems/tags';
import { tasksApi, type Task, type TaskChanges, type TaskStatus } from '@/services/api/tasksApi';
import { workItemsApi } from '@/services/api/workItemsApi';
import { useToastStore } from '@/stores/toast';
import { changesOf, sortTasks } from './taskStatuses';

/** Message affiché quand une modification n'a pas pu être enregistrée. */
export const SAVE_ERROR_MESSAGE = "La modification n'a pas pu être enregistrée.";

/**
 * Tâches de la page et actions associées.
 *
 * L'état appartient à la page (pas de store global) et vient toujours du
 * serveur : chaque action applique d'abord le changement à l'écran pour garder
 * la réactivité de l'application existante, l'envoie à l'API, puis recharge
 * tâches et étiquettes (un renommage peut changer les étiquettes des autres
 * cartes). En cas d'échec, le rechargement rétablit l'état réel et un message
 * est affiché.
 */
export function useTasks() {
  const toast = useToastStore();
  const tasks = ref<Task[]>([]);
  const tags = ref<TagCount[]>([]);
  const loaded = ref(false);
  const loadError = ref(false);

  /** Tâches non terminées (« N à traiter »). */
  const openCount = computed(() => tasks.value.filter((task) => task.status !== 'DONE').length);

  async function reload(): Promise<void> {
    const [nextTasks, nextTags] = await Promise.all([tasksApi.list(), workItemsApi.tags()]);
    tasks.value = nextTasks;
    tags.value = nextTags;
  }

  /** Premier chargement de la page. */
  async function load(): Promise<void> {
    try {
      await reload();
      loadError.value = false;
    } catch {
      loadError.value = true;
    } finally {
      loaded.value = true;
    }
  }

  async function persist(call: () => Promise<unknown>): Promise<boolean> {
    let saved = true;
    try {
      await call();
    } catch {
      saved = false;
      toast.notify(SAVE_ERROR_MESSAGE);
    }
    await reload().catch(() => undefined);
    return saved;
  }

  function find(id: string): Task | undefined {
    return tasks.value.find((task) => task.id === id);
  }

  /** Applique localement puis enregistre l'état complet d'une tâche. */
  async function change(id: string, update: Partial<TaskChanges>): Promise<boolean> {
    const task = find(id);
    if (!task) return false;
    const changes = { ...changesOf(task), ...update };
    Object.assign(task, changes, { closed: changes.status === 'DONE' });
    tasks.value = sortTasks(tasks.value);
    return persist(() => tasksApi.update(id, changes));
  }

  async function add(title: string, priority: boolean): Promise<void> {
    if (!title.trim()) return;
    await persist(() => tasksApi.create(title.trim(), priority));
  }

  /** Glisser-déposer vers une autre colonne. */
  const setStatus = (id: string, status: TaskStatus) => change(id, { status });

  /** Case à cocher : terminée ↔ à faire. */
  function toggleDone(id: string): Promise<boolean> {
    const task = find(id);
    return change(id, { status: task?.status === 'DONE' ? 'TODO' : 'DONE' });
  }

  function togglePriority(id: string): Promise<boolean> {
    const task = find(id);
    return change(id, { priority: !task?.priority });
  }

  /** Renommage en place (double-clic) ; un titre vide est ignoré. */
  function rename(id: string, title: string): Promise<boolean> {
    if (!title.trim()) return Promise.resolve(false);
    return change(id, { title: title.trim() });
  }

  async function remove(id: string): Promise<void> {
    tasks.value = tasks.value.filter((task) => task.id !== id);
    await persist(() => tasksApi.remove(id));
  }

  return {
    tasks,
    tags,
    loaded,
    loadError,
    openCount,
    load,
    add,
    change,
    setStatus,
    toggleDone,
    togglePriority,
    rename,
    remove,
  };
}
