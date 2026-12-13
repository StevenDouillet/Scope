import { describe, expect, it } from 'vitest';
import type { Task } from '@/services/api/tasksApi';
import { sortTasks, TASK_COLUMNS } from './taskStatuses';

const task = (id: string, status: Task['status'], priority: boolean, createdAt: string): Task => ({
  id,
  title: id,
  status,
  priority,
  deadline: null,
  closed: status === 'DONE',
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
