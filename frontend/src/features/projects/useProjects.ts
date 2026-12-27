import { ref } from 'vue';
import { placeInColumn } from '@/features/workitems/boardOrder';
import type { TagCount } from '@/features/workitems/tags';
import { useServerSync } from '@/features/workitems/useServerSync';
import {
  projectsApi,
  type Project,
  type ProjectStatus,
  type Subtask,
  type SubtaskStatus,
} from '@/services/api/projectsApi';
import { workItemsApi } from '@/services/api/workItemsApi';
import { localSubtask, payloadOf, progressOf, sortProjects } from './projectStatuses';

/** Champs d'un projet modifiables depuis la page. */
export type ProjectChanges = Partial<
  Pick<Project, 'title' | 'status' | 'deadline' | 'logo' | 'subtasks'>
>;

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

  /**
   * Applique localement puis enregistre l'état complet d'un projet. Le logo a sa propre
   * requête, envoyée seulement s'il change : il est bien plus lourd que le reste.
   */
  async function change(id: string, changes: ProjectChanges): Promise<boolean> {
    const project = find(id);
    if (!project) return false;
    const logoChanged = changes.logo !== undefined && changes.logo !== project.logo;
    // Comme le serveur : un projet qui change de colonne passe en tête.
    if (changes.status !== undefined && changes.status !== project.status) project.position = 0;
    Object.assign(project, changes);
    project.closed = project.status === 'DONE';
    project.progress = progressOf(project.subtasks);
    projects.value = sortProjects(projects.value);
    const payload = payloadOf(project);
    const { logo } = project;
    return persist(async () => {
      await projectsApi.update(id, payload);
      if (logoChanged) await projectsApi.setLogo(id, logo);
    });
  }

  async function add(title: string, status: ProjectStatus): Promise<void> {
    if (!title.trim()) return;
    await persist(() => projectsApi.create(title.trim(), status));
  }

  const setStatus = (id: string, status: ProjectStatus) => change(id, { status });

  /** Glisser-déposer : place le projet dans une colonne, avant `beforeId` ou à la fin. */
  async function move(
    id: string,
    status: ProjectStatus,
    beforeId: string | null,
  ): Promise<boolean> {
    const project = find(id);
    if (!project) return false;
    const statusChanged = project.status !== status;
    Object.assign(project, { status, closed: status === 'DONE' });
    const payload = payloadOf(project);
    const ids = placeInColumn(projects.value, project, beforeId);
    projects.value = sortProjects(projects.value);
    return persist(async () => {
      if (statusChanged) await projectsApi.update(id, payload);
      await workItemsApi.reorder('PROJECT', ids);
    });
  }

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

  /** Ajoute une étape à la fin de la liste de la carte. */
  function addSubtask(id: string, title: string): Promise<boolean> {
    if (!title.trim()) return Promise.resolve(false);
    return editSubtasks(id, (subtasks) => [...subtasks, localSubtask(title.trim())]);
  }

  /** Crée une étape en tête d'une colonne du kanban du projet. */
  function createSubtask(id: string, title: string, status: SubtaskStatus): Promise<boolean> {
    if (!title.trim()) return Promise.resolve(false);
    return editSubtasks(id, (subtasks) => [localSubtask(title.trim(), status), ...subtasks]);
  }

  /** Place une étape dans une colonne du kanban du projet, avant `beforeId` ou à la fin. */
  function moveSubtask(
    id: string,
    subtaskId: string,
    status: SubtaskStatus,
    beforeId: string | null,
  ): Promise<boolean> {
    return editSubtasks(id, (subtasks) => {
      const step = subtasks.find((s) => s.id === subtaskId);
      if (!step) return subtasks;
      const others = subtasks.filter((s) => s.id !== subtaskId);
      const index = others.findIndex((s) => s.id === beforeId);
      others.splice(index === -1 ? others.length : index, 0, { ...step, status });
      return others;
    });
  }

  /** Case à cocher : termine l'étape, ou la remet à faire. */
  function toggleSubtask(id: string, subtaskId: string): Promise<boolean> {
    return editSubtasks(id, (subtasks) =>
      subtasks.map((s) =>
        s.id === subtaskId ? { ...s, status: s.status === 'DONE' ? 'TODO' : 'DONE' } : s,
      ),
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
    load,
    add,
    change,
    move,
    setStatus,
    rename,
    remove,
    addSubtask,
    createSubtask,
    moveSubtask,
    toggleSubtask,
    renameSubtask,
    removeSubtask,
  };
}
