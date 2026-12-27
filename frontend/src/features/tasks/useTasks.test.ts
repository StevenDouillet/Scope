import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '@/services/api/apiError';
import { tasksApi } from '@/services/api/tasksApi';
import { workItemsApi } from '@/services/api/workItemsApi';
import { useToastStore } from '@/stores/toast';
import { aTask } from './testing';
import { saveErrorMessage, useTasks } from './useTasks';

describe('tâches de la page', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    vi.spyOn(workItemsApi, 'tags').mockResolvedValue([]);
  });

  it('charge les tâches et compte celles à traiter', async () => {
    vi.spyOn(tasksApi, 'list').mockResolvedValue([
      aTask({ id: 'a' }),
      aTask({ id: 'b', status: 'DONE' }),
    ]);
    const tasks = useTasks();

    await tasks.load();

    expect(tasks.tasks.value).toHaveLength(2);
    expect(tasks.openCount.value).toBe(1);
    expect(tasks.loadError.value).toBe(false);
  });

  it('signale un échec de chargement', async () => {
    vi.spyOn(tasksApi, 'list').mockRejectedValue(new ApiError({ status: 0, title: 'Hors ligne' }));
    const tasks = useTasks();

    await tasks.load();

    expect(tasks.loadError.value).toBe(true);
    expect(tasks.loaded.value).toBe(true);
  });

  it('déplace la carte tout de suite puis envoie l’état complet', async () => {
    const list = vi.spyOn(tasksApi, 'list').mockResolvedValue([aTask({ id: 'a', priority: true })]);
    const update = vi.spyOn(tasksApi, 'update').mockImplementation(() => {
      // L'écran est déjà à jour avant la réponse du serveur.
      expect(tasks.tasks.value[0]?.status).toBe('DOING');
      return Promise.resolve(aTask({ id: 'a', status: 'DOING' }));
    });
    const reorder = vi.spyOn(workItemsApi, 'reorder').mockResolvedValue(undefined);
    const tasks = useTasks();
    await tasks.load();
    list.mockResolvedValue([aTask({ id: 'a', status: 'DOING', priority: true })]);

    await tasks.move('a', 'DOING', null);

    expect(update).toHaveBeenCalledWith('a', {
      title: 'TT sondes',
      status: 'DOING',
      priority: true,
      deadline: null,
    });
    expect(reorder).toHaveBeenCalledWith('TASK', ['a']);
    expect(list).toHaveBeenCalledTimes(2);
  });

  it('ordonne une colonne sans renvoyer le contenu de la carte', async () => {
    vi.spyOn(tasksApi, 'list').mockImplementation(() =>
      Promise.resolve([aTask({ id: 'a' }), aTask({ id: 'b' }), aTask({ id: 'c' })]),
    );
    const update = vi.spyOn(tasksApi, 'update');
    const reorder = vi.spyOn(workItemsApi, 'reorder').mockImplementation(() => {
      expect(tasks.tasks.value.map((task) => task.id)).toEqual(['a', 'c', 'b']);
      return Promise.resolve(undefined);
    });
    const tasks = useTasks();
    await tasks.load();

    await tasks.move('c', 'TODO', 'b');

    expect(reorder).toHaveBeenCalledWith('TASK', ['a', 'c', 'b']);
    expect(update).not.toHaveBeenCalled();
  });

  it('coche une tâche terminée pour la rouvrir', async () => {
    vi.spyOn(tasksApi, 'list').mockResolvedValue([aTask({ id: 'a', status: 'DONE' })]);
    const update = vi.spyOn(tasksApi, 'update').mockResolvedValue(aTask());
    const tasks = useTasks();
    await tasks.load();

    await tasks.toggleDone('a');

    expect(update).toHaveBeenCalledWith('a', expect.objectContaining({ status: 'TODO' }));
  });

  it('rétablit l’état du serveur et prévient en cas d’échec', async () => {
    // Nouvelle copie à chaque appel, comme une vraie réponse HTTP.
    vi.spyOn(tasksApi, 'list').mockImplementation(() => Promise.resolve([aTask({ id: 'a' })]));
    vi.spyOn(tasksApi, 'update').mockRejectedValue(new ApiError({ status: 500, title: 'Erreur' }));
    const tasks = useTasks();
    await tasks.load();

    const saved = await tasks.togglePriority('a');

    expect(saved).toBe(false);
    expect(tasks.tasks.value[0]?.priority).toBe(false);
    expect(useToastStore().message).toBe(saveErrorMessage());
  });

  it('ignore un renommage vide', async () => {
    vi.spyOn(tasksApi, 'list').mockResolvedValue([aTask({ id: 'a' })]);
    const update = vi.spyOn(tasksApi, 'update');
    const tasks = useTasks();
    await tasks.load();

    await tasks.rename('a', '   ');

    expect(update).not.toHaveBeenCalled();
  });

  it('retire la carte supprimée', async () => {
    const list = vi.spyOn(tasksApi, 'list').mockResolvedValue([aTask({ id: 'a' })]);
    const remove = vi.spyOn(tasksApi, 'remove').mockResolvedValue(undefined);
    const tasks = useTasks();
    await tasks.load();
    list.mockResolvedValue([]);

    await tasks.remove('a');

    expect(remove).toHaveBeenCalledWith('a');
    expect(tasks.tasks.value).toEqual([]);
  });
});
