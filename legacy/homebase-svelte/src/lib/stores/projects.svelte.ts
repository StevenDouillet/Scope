import { createProject, createSubtask, sortProjects } from '../domain/projects';
import type { Project, ProjectStatus } from '../models';
import { SYNC_KEYS } from '../services/storage-keys';
import { syncStorage } from '../services/sync-storage.service';
import { debounce } from '../utils/debounce';
import { tagsStore } from './tags.svelte';

/** Projets et idées au long cours, avec sous-tâches. */
class ProjectsStore {
  items = $state<Project[]>([]);

  readonly activeCount = $derived(this.items.filter((p) => p.status === 'active').length);
  readonly ideaCount = $derived(this.items.filter((p) => p.status === 'idea').length);
  readonly active = $derived(sortProjects(this.items.filter((p) => p.status === 'active')));
  /** Tous les projets triés, filtrés par étiquette (kanban). */
  readonly visible = $derived(sortProjects(tagsStore.filter(this.items)));

  readonly save = debounce(() => {
    syncStorage
      .setList(SYNC_KEYS.projects, $state.snapshot(this.items))
      .catch((e) => console.warn('[projects] sync', e));
  }, 400);

  async load(): Promise<void> {
    this.items = (await syncStorage.getList<Project>(SYNC_KEYS.projects)) ?? [];
  }

  async refresh(): Promise<void> {
    if (this.save.pending) return;
    const stored = await syncStorage.getList<Project>(SYNC_KEYS.projects);
    if (stored) this.items = stored;
  }

  #find(id: string): Project | undefined {
    return this.items.find((p) => p.id === id);
  }

  add(text: string): void {
    if (!text.trim()) return;
    this.items.push(createProject(text));
    this.save();
  }

  setStatus(id: string, status: ProjectStatus): void {
    const project = this.#find(id);
    if (!project) return;
    project.status = status;
    this.save();
  }

  rename(id: string, text: string): void {
    const project = this.#find(id);
    if (!project || !text.trim()) return;
    project.text = text.trim();
    this.save();
  }

  /** Modification depuis la fenêtre d'édition. */
  update(id: string, fields: Partial<Pick<Project, 'text' | 'status' | 'deadline'>>): void {
    const project = this.#find(id);
    if (!project) return;
    Object.assign(project, fields);
    this.save();
  }

  remove(id: string): void {
    this.items = this.items.filter((p) => p.id !== id);
    this.save();
  }

  addSubtask(id: string, text: string): void {
    const project = this.#find(id);
    if (!project || !text.trim()) return;
    project.subtasks.push(createSubtask(text));
    this.save();
  }

  toggleSubtask(id: string, subId: string): void {
    const sub = this.#find(id)?.subtasks.find((s) => s.id === subId);
    if (!sub) return;
    sub.done = !sub.done;
    this.save();
  }

  renameSubtask(id: string, subId: string, text: string): void {
    const sub = this.#find(id)?.subtasks.find((s) => s.id === subId);
    if (!sub || !text.trim()) return;
    sub.text = text.trim();
    this.save();
  }

  removeSubtask(id: string, subId: string): void {
    const project = this.#find(id);
    if (!project) return;
    project.subtasks = project.subtasks.filter((s) => s.id !== subId);
    this.save();
  }
}

export const projectsStore = new ProjectsStore();
