import { computed, ref } from 'vue';
import type { TagCount } from '@/features/workitems/tags';
import { tasksApi, type Task, type TaskChanges, type TaskStatus } from '@/services/api/tasksApi';
import { workItemsApi } from '@/services/api/workItemsApi';
import { useServerSync } from '@/features/workitems/useServerSync';
import { placeInColumn } from '@/features/workitems/boardOrder';
import { useCountersStore } from '@/stores/counters';
import { changesOf, sortTasks } from './taskStatuses';

export { saveErrorMessage } from '@/features/workitems/useServerSync';

/**
 * Tâches de la page et actions associées.
 *
 * L'état appartient à la page (pas de store global) et vient toujours du
 * serveur : chaque action applique d'abord le changement à l'écran pour rester
 * réactive, l'envoie à l'API, puis recharge
 * tâches et étiquettes (un renommage peut changer les étiquettes des autres
 * cartes). En cas d'échec, le rechargement rétablit l'état réel et un message
 * est affiché.
 */
export function useTasks() {
  const counters = useCountersStore();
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
    counters.openTasks = openCount.value;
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

  const { persist } = useServerSync(reload);

  function find(id: string): Task | undefined {
    return tasks.value.find((task) => task.id === id);
  }

  /** Applique localement puis enregistre l'état complet d'une tâche. */
  async function change(id: string, update: Partial<TaskChanges>): Promise<boolean> {
    const task = find(id);
    if (!task) return false;
    const changes = { ...changesOf(task), ...update };
    // Comme le serveur : une carte qui change de colonne ou devient prioritaire passe en tête.
    if (changes.status !== task.status || (changes.priority && !task.priority)) task.position = 0;
    Object.assign(task, changes, { closed: changes.status === 'DONE' });
    tasks.value = sortTasks(tasks.value);
    return persist(() => tasksApi.update(id, changes));
  }

  async function add(title: string, priority: boolean, status: TaskStatus = 'TODO'): Promise<void> {
    if (!title.trim()) return;
    await persist(() => tasksApi.create(title.trim(), priority, status));
  }

  /** Bouton de statut de la vue d’ensemble. */
  const setStatus = (id: string, status: TaskStatus) => change(id, { status });

  /** Glisser-déposer : place la carte dans une colonne, avant `beforeId` ou à la fin. */
  async function move(id: string, status: TaskStatus, beforeId: string | null): Promise<boolean> {
    const task = find(id);
    if (!task) return false;
    const statusChanged = task.status !== status;
    const changes = { ...changesOf(task), status };
    Object.assign(task, { status, closed: status === 'DONE' });
    const ids = placeInColumn(tasks.value, task, beforeId);
    tasks.value = sortTasks(tasks.value);
    return persist(async () => {
      if (statusChanged) await tasksApi.update(id, changes);
      await workItemsApi.reorder('TASK', ids);
    });
  }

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
    move,
    setStatus,
    toggleDone,
    togglePriority,
    rename,
    remove,
  };
}
