import { describe, expect, it } from 'vitest';
import type { Task } from '@/services/api/tasksApi';
import { nextTaskStatus, sortTasks, TASK_COLUMNS, taskStatusLabel } from './taskStatuses';

const task = (id: string, status: Task['status'], priority: boolean, createdAt: string): Task => ({
  id,
  title: id,
  status,
  priority,
  deadline: null,
  closed: status === 'DONE',
  position: 0,
  tags: [],
  createdAt,
  updatedAt: createdAt,
});

describe('statuts des tâches', () => {
  it('intitule la dernière colonne « Terminées »', () => {
    expect(TASK_COLUMNS.map((c) => c.label)).toEqual([
      'À faire',
      'En cours',
      'En attente',
      'Terminées',
    ]);
  });

  it('trie par statut, puis prioritaires, puis les plus récentes', () => {
    const sorted = sortTasks([
      task('finie', 'DONE', true, '2026-12-14T10:00:00Z'),
      task('vieille', 'TODO', false, '2026-12-01T10:00:00Z'),
      task('récente', 'TODO', false, '2026-12-14T10:00:00Z'),
      task('prio', 'TODO', true, '2026-11-01T10:00:00Z'),
      task('en cours', 'DOING', false, '2026-10-01T10:00:00Z'),
    ]);
    expect(sorted.map((t) => t.id)).toEqual(['en cours', 'prio', 'récente', 'vieille', 'finie']);
  });
});

describe('bouton de statut', () => {
  it('fait tourner à faire → en cours → en attente → à faire', () => {
    expect(nextTaskStatus('TODO')).toBe('DOING');
    expect(nextTaskStatus('DOING')).toBe('WAITING');
    expect(nextTaskStatus('WAITING')).toBe('TODO');
    expect(taskStatusLabel('WAITING')).toBe('En attente');
  });
});
