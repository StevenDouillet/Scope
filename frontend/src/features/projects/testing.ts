import type { Project, Subtask } from '@/services/api/projectsApi';
import { progressOf } from './projectStatuses';

/** Projet de test ; les champs omis prennent des valeurs neutres. */
export function aProject(overrides: Partial<Project> = {}): Project {
  const status = overrides.status ?? 'IDEA';
  const subtasks: Subtask[] = overrides.subtasks ?? [];
  return {
    id: 'project-1',
    title: 'Scope',
    status,
    deadline: null,
    logo: null,
    closed: status === 'DONE',
    position: 0,
    subtasks,
    progress: progressOf(subtasks),
    tags: [],
    createdAt: '2026-12-14T10:00:00Z',
    updatedAt: '2026-12-14T10:00:00Z',
    ...overrides,
  };
}
