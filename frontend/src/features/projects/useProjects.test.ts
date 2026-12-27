import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { saveErrorMessage } from '@/features/workitems/useServerSync';
import { ApiError } from '@/services/api/apiError';
import { projectsApi, type Subtask } from '@/services/api/projectsApi';
import { workItemsApi } from '@/services/api/workItemsApi';
import { useToastStore } from '@/stores/toast';
import { aProject } from './testing';
import { useProjects } from './useProjects';

const design: Subtask = { id: 's1', title: 'Design', status: 'TODO' };

describe('projets de la page', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    vi.spyOn(workItemsApi, 'tags').mockResolvedValue([]);
  });

  it('charge les projets et compte ceux en cours et les idées', async () => {
    vi.spyOn(projectsApi, 'list').mockResolvedValue([
      aProject({ id: 'a', status: 'ACTIVE' }),
      aProject({ id: 'b' }),
      aProject({ id: 'c' }),
      aProject({ id: 'd', status: 'DONE' }),
    ]);
    const projects = useProjects();

    await projects.load();

    expect(projects.activeCount.value).toBe(1);
    expect(projects.ideaCount.value).toBe(2);
  });

  it('change le statut tout de suite puis envoie l’état complet', async () => {
    const list = vi
      .spyOn(projectsApi, 'list')
      .mockImplementation(() => Promise.resolve([aProject({ id: 'a', subtasks: [design] })]));
    const update = vi.spyOn(projectsApi, 'update').mockImplementation(() => {
      expect(projects.projects.value[0]?.status).toBe('ACTIVE');
      return Promise.resolve(aProject());
    });
    const projects = useProjects();
    await projects.load();

    await projects.setStatus('a', 'ACTIVE');

    expect(update).toHaveBeenCalledWith('a', {
      title: 'Scope',
      status: 'ACTIVE',
      deadline: null,
      subtasks: [{ id: 's1', title: 'Design', status: 'TODO' }],
    });
    expect(list).toHaveBeenCalledTimes(2);
  });

  it('ajoute une sous-tâche en fin de liste, sans identifiant', async () => {
    vi.spyOn(projectsApi, 'list').mockImplementation(() =>
      Promise.resolve([aProject({ id: 'a', subtasks: [design] })]),
    );
    const update = vi.spyOn(projectsApi, 'update').mockImplementation((_id, payload) => {
      expect(projects.projects.value[0]?.progress.total).toBe(2);
      expect(payload.subtasks).toEqual([
        { id: 's1', title: 'Design', status: 'TODO' },
        { id: null, title: 'SSO', status: 'TODO' },
      ]);
      return Promise.resolve(aProject());
    });
    const projects = useProjects();
    await projects.load();

    await projects.addSubtask('a', '  SSO ');

    expect(update).toHaveBeenCalledOnce();
  });

  it('coche, renomme et supprime une sous-tâche', async () => {
    vi.spyOn(projectsApi, 'list').mockImplementation(() =>
      Promise.resolve([aProject({ id: 'a', subtasks: [design] })]),
    );
    const update = vi.spyOn(projectsApi, 'update').mockResolvedValue(aProject());
    const projects = useProjects();
    await projects.load();

    await projects.toggleSubtask('a', 's1');
    await projects.renameSubtask('a', 's1', 'Design v2');
    await projects.removeSubtask('a', 's1');

    expect(update.mock.calls.map(([, payload]) => payload.subtasks)).toEqual([
      [{ id: 's1', title: 'Design', status: 'DONE' }],
      [{ id: 's1', title: 'Design v2', status: 'TODO' }],
      [],
    ]);
  });

  it('range une étape dans une autre colonne du kanban', async () => {
    vi.spyOn(projectsApi, 'list').mockImplementation(() =>
      Promise.resolve([aProject({ id: 'a', subtasks: [design] })]),
    );
    const update = vi.spyOn(projectsApi, 'update').mockResolvedValue(aProject());
    const projects = useProjects();
    await projects.load();

    await projects.setSubtaskStatus('a', 's1', 'ACTIVE');

    expect(update.mock.calls[0]?.[1].subtasks).toEqual([
      { id: 's1', title: 'Design', status: 'ACTIVE' },
    ]);
  });

  it('n’envoie le logo que s’il a changé', async () => {
    vi.spyOn(projectsApi, 'list').mockImplementation(() =>
      Promise.resolve([aProject({ id: 'a', logo: 'data:image/png;base64,AAAA' })]),
    );
    vi.spyOn(projectsApi, 'update').mockResolvedValue(aProject());
    const setLogo = vi.spyOn(projectsApi, 'setLogo').mockResolvedValue(aProject());
    const projects = useProjects();
    await projects.load();

    await projects.change('a', { title: 'Scope web', logo: 'data:image/png;base64,AAAA' });
    expect(setLogo).not.toHaveBeenCalled();

    await projects.change('a', { logo: null });
    expect(setLogo).toHaveBeenCalledExactlyOnceWith('a', null);
  });

  it('ignore un titre vide', async () => {
    vi.spyOn(projectsApi, 'list').mockResolvedValue([aProject({ id: 'a' })]);
    const create = vi.spyOn(projectsApi, 'create');
    const update = vi.spyOn(projectsApi, 'update');
    const projects = useProjects();
    await projects.load();

    await projects.add('   ');
    await projects.rename('a', ' ');
    await projects.addSubtask('a', '');

    expect(create).not.toHaveBeenCalled();
    expect(update).not.toHaveBeenCalled();
  });

  it('rétablit l’état du serveur et prévient si l’enregistrement échoue', async () => {
    vi.spyOn(projectsApi, 'list').mockImplementation(() =>
      Promise.resolve([aProject({ id: 'a' })]),
    );
    vi.spyOn(projectsApi, 'update').mockRejectedValue(
      new ApiError({ status: 500, title: 'Erreur' }),
    );
    const projects = useProjects();
    await projects.load();

    const saved = await projects.setStatus('a', 'DONE');

    expect(saved).toBe(false);
    expect(projects.projects.value[0]?.status).toBe('IDEA');
    expect(useToastStore().message).toBe(saveErrorMessage());
  });
});
