import { computed, ref } from 'vue';
import type { TagCount } from '@/features/workitems/tags';
import { useServerSync } from '@/features/workitems/useServerSync';
import {
  projectsApi,
  type Project,
  type ProjectStatus,
  type Subtask,
} from '@/services/api/projectsApi';
import { workItemsApi } from '@/services/api/workItemsApi';
import { localSubtask, payloadOf, progressOf, sortProjects } from './projectStatuses';

/** Champs d'un projet modifiables depuis la page. */
export type ProjectChanges = Partial<Pick<Project, 'title' | 'status' | 'deadline' | 'subtasks'>>;

/**
 * Projets de la page et actions associées.
 *
 * Même fonctionnement que la page Tâches : chaque action est appliquée à
 * l'écran, l'état complet du projet (sous-tâches comprises) est envoyé à
 * l'API, puis projets et étiquettes sont rechargés.
 */
export function useProjects() {
  const projects = ref<Project[]>([]);
  const tags = ref<TagCount[]>([]);
  const loaded = ref(false);
  const loadError = ref(false);

  const activeCount = computed(() => projects.value.filter((p) => p.status === 'ACTIVE').length);
  const ideaCount = computed(() => projects.value.filter((p) => p.status === 'IDEA').length);

  async function reload(): Promise<void> {
    const [nextProjects, nextTags] = await Promise.all([projectsApi.list(), workItemsApi.tags()]);
    projects.value = nextProjects;
    tags.value = nextTags;
  }

  const { persist } = useServerSync(reload);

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

  function find(id: string): Project | undefined {
    return projects.value.find((project) => project.id === id);
  }

  /** Applique localement puis enregistre l'état complet d'un projet. */
  async function change(id: string, changes: ProjectChanges): Promise<boolean> {
    const project = find(id);
    if (!project) return false;
    Object.assign(project, changes);
    project.closed = project.status === 'DONE';
    project.progress = progressOf(project.subtasks);
    projects.value = sortProjects(projects.value);
    const payload = payloadOf(project);
    return persist(() => projectsApi.update(id, payload));
  }

  async function add(title: string): Promise<void> {
    if (!title.trim()) return;
    await persist(() => projectsApi.create(title.trim()));
  }

  const setStatus = (id: string, status: ProjectStatus) => change(id, { status });

  /** Renommage en place (double-clic) ; un titre vide est ignoré. */
  function rename(id: string, title: string): Promise<boolean> {
    if (!title.trim()) return Promise.resolve(false);
    return change(id, { title: title.trim() });
  }

  async function remove(id: string): Promise<void> {
    projects.value = projects.value.filter((project) => project.id !== id);
    await persist(() => projectsApi.remove(id));
  }

  function editSubtasks(id: string, edit: (subtasks: Subtask[]) => Subtask[]): Promise<boolean> {
    const project = find(id);
    if (!project) return Promise.resolve(false);
    return change(id, { subtasks: edit(project.subtasks.map((subtask) => ({ ...subtask }))) });
  }

  function addSubtask(id: string, title: string): Promise<boolean> {
    if (!title.trim()) return Promise.resolve(false);
    return editSubtasks(id, (subtasks) => [...subtasks, localSubtask(title.trim())]);
  }

  function toggleSubtask(id: string, subtaskId: string): Promise<boolean> {
    return editSubtasks(id, (subtasks) =>
      subtasks.map((s) => (s.id === subtaskId ? { ...s, done: !s.done } : s)),
    );
  }

  function renameSubtask(id: string, subtaskId: string, title: string): Promise<boolean> {
    if (!title.trim()) return Promise.resolve(false);
    return editSubtasks(id, (subtasks) =>
      subtasks.map((s) => (s.id === subtaskId ? { ...s, title: title.trim() } : s)),
    );
  }

  function removeSubtask(id: string, subtaskId: string): Promise<boolean> {
    return editSubtasks(id, (subtasks) => subtasks.filter((s) => s.id !== subtaskId));
  }

  return {
    projects,
    tags,
    loaded,
    loadError,
    activeCount,
    ideaCount,
    load,
    add,
    change,
    setStatus,
    rename,
    remove,
    addSubtask,
    toggleSubtask,
    renameSubtask,
    removeSubtask,
  };
}
