import type { Task } from '@/services/api/tasksApi';

/** Tâche de test ; les champs omis prennent des valeurs neutres. */
export function aTask(overrides: Partial<Task> = {}): Task {
  const status = overrides.status ?? 'TODO';
  return {
    id: 'task-1',
    title: 'TT sondes',
    status,
    priority: false,
    deadline: null,
    closed: status === 'DONE',
    position: 0,
    tags: [],
    createdAt: '2026-12-14T10:00:00Z',
    updatedAt: '2026-12-14T10:00:00Z',
    ...overrides,
  };
}
