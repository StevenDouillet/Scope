import { createTask, defaultTasks, filterTasks, migrateTask, sortTasks } from '../domain/tasks';
import type { Task, TaskFilter, TaskStatus } from '../models';
import { SYNC_KEYS } from '../services/storage-keys';
import { syncStorage } from '../services/sync-storage.service';
import { debounce } from '../utils/debounce';
import { tagsStore } from './tags.svelte';

/** Tâches du quotidien. */
class TasksStore {
  items = $state<Task[]>([]);
  filter = $state<TaskFilter>('active');

  readonly count = $derived({
    todo: this.items.filter((t) => t.status === 'todo').length,
    doing: this.items.filter((t) => t.status === 'doing').length,
    waiting: this.items.filter((t) => t.status === 'waiting').length,
    done: this.items.filter((t) => t.status === 'done').length,
  });
  readonly openCount = $derived(this.items.length - this.count.done);
  readonly doneCount = $derived(this.count.done);
  readonly visible = $derived(sortTasks(filterTasks(tagsStore.filter(this.items), this.filter)));

  /** Écritures groupées : chrome.storage.sync limite le nombre d'écritures/minute. */
  readonly save = debounce(() => {
    syncStorage
      .setList(SYNC_KEYS.tasks, $state.snapshot(this.items))
      .catch((e) => console.warn('[tasks] sync', e));
  }, 400);

  async load(): Promise<void> {
    const stored = await syncStorage.getList<Task>(SYNC_KEYS.tasks);
    if (stored) {
      this.items = stored.map(migrateTask);
    } else {
      this.items = defaultTasks();
      this.save();
    }
  }

  /** Rechargement suite à une modification depuis un autre onglet / PC. */
  async refresh(): Promise<void> {
    if (this.save.pending) return;
    const stored = await syncStorage.getList<Task>(SYNC_KEYS.tasks);
    if (stored) this.items = stored.map(migrateTask);
  }

  #find(id: string): Task | undefined {
    return this.items.find((t) => t.id === id);
  }

  add(text: string, prio = false): void {
    if (!text.trim()) return;
    this.items.push(createTask(text, prio));
    this.save();
  }

  setStatus(id: string, status: TaskStatus): void {
    const task = this.#find(id);
    if (!task) return;
    task.status = status;
    this.save();
  }

  /** Case à cocher : terminée ↔ à faire. */
  toggle(id: string): void {
    const task = this.#find(id);
    if (task) this.setStatus(id, task.status === 'done' ? 'todo' : 'done');
  }

  togglePrio(id: string): void {
    const task = this.#find(id);
    if (!task) return;
    task.prio = !task.prio;
    this.save();
  }

  rename(id: string, text: string): void {
    const task = this.#find(id);
    if (!task || !text.trim()) return;
    task.text = text.trim();
    this.save();
  }

  /** Modification depuis la fenêtre d'édition. */
  update(id: string, fields: Partial<Pick<Task, 'text' | 'status' | 'prio' | 'deadline'>>): void {
    const task = this.#find(id);
    if (!task) return;
    Object.assign(task, fields);
    this.save();
  }

  remove(id: string): void {
    this.items = this.items.filter((t) => t.id !== id);
    this.save();
  }

  clearDone(): void {
    this.items = this.items.filter((t) => t.status !== 'done');
    this.save();
  }
}

export const tasksStore = new TasksStore();
