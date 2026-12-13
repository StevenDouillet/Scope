import { describe, expect, it } from 'vitest';
import type { Task, TaskStatus } from '../models';
import { createTask, filterTasks, migrateTask, nextTaskStatus, sortTasks } from './tasks';

const t = (id: string, status: TaskStatus, prio: boolean, created: number): Task => ({
  id,
  text: id,
  status,
  prio,
  created,
});

describe('tasks', () => {
  const list = [
    t('a', 'done', true, 1),
    t('b', 'todo', false, 2),
    t('c', 'todo', true, 1),
    t('d', 'waiting', false, 3),
    t('e', 'doing', false, 0),
  ];

  it('trie : en cours, à faire, en attente, terminées ; puis prioritaires', () => {
    expect(sortTasks(list).map((x) => x.id)).toEqual(['e', 'c', 'b', 'd', 'a']);
  });

  it('filtre par statut', () => {
    expect(filterTasks(list, 'active')).toHaveLength(4);
    expect(filterTasks(list, 'waiting').map((x) => x.id)).toEqual(['d']);
    expect(filterTasks(list, 'all')).toHaveLength(5);
  });

  it('fait tourner le statut sans passer par « terminée »', () => {
    expect(nextTaskStatus('todo')).toBe('doing');
    expect(nextTaskStatus('doing')).toBe('waiting');
    expect(nextTaskStatus('waiting')).toBe('todo');
  });

  it('migre les anciennes tâches done/!done', () => {
    const legacy = { id: 'x', text: 'x', done: true, prio: false, created: 1 } as unknown as Task;
    expect(migrateTask(legacy)).toEqual({
      id: 'x',
      text: 'x',
      status: 'done',
      prio: false,
      created: 1,
      deadline: null,
    });
  });

  it('conserve la deadline au chargement', () => {
    const t = { ...createTask('a', false, 1), deadline: '2026-12-20' };
    expect(migrateTask(t).deadline).toBe('2026-12-20');
  });

  it('crée une tâche nettoyée', () => {
    expect(createTask('  Appeler  ', true, 42)).toMatchObject({
      text: 'Appeler',
      prio: true,
      status: 'todo',
      created: 42,
    });
  });
});
