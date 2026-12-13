import { describe, expect, it } from 'vitest';
import {
  localSubtask,
  payloadOf,
  progressOf,
  PROJECT_COLUMNS,
  sortProjects,
} from './projectStatuses';
import { aProject } from './testing';

describe('statuts des projets', () => {
  it('intitule les colonnes au pluriel comme l’existant', () => {
    expect(PROJECT_COLUMNS.map((column) => column.label)).toEqual([
      'Idées',
      'En cours',
      'En pause',
      'Finis',
    ]);
  });

  it('trie en cours, idées, en pause, finis, puis du plus ancien au plus récent', () => {
    const sorted = sortProjects([
      aProject({ id: 'fini', status: 'DONE' }),
      aProject({ id: 'idée récente', createdAt: '2026-12-14T11:00:00Z' }),
      aProject({ id: 'pause', status: 'PAUSED' }),
      aProject({ id: 'idée ancienne', createdAt: '2026-12-01T10:00:00Z' }),
      aProject({ id: 'actif', status: 'ACTIVE' }),
    ]);

    expect(sorted.map((project) => project.id)).toEqual([
      'actif',
      'idée ancienne',
      'idée récente',
      'pause',
      'fini',
    ]);
  });

  it('calcule la progression des sous-tâches', () => {
    expect(progressOf([])).toEqual({ done: 0, total: 0, percent: 0 });
    expect(
      progressOf([
        { id: 'a', title: 'a', done: true },
        { id: 'b', title: 'b', done: false },
        { id: 'c', title: 'c', done: false },
        { id: 'd', title: 'd', done: false },
      ]),
    ).toEqual({ done: 1, total: 4, percent: 25 });
  });

  it('envoie les sous-tâches ajoutées à l’écran sans identifiant', () => {
    const project = aProject({
      subtasks: [{ id: 'server-id', title: 'Design', done: true }, localSubtask('SSO')],
    });

    expect(payloadOf(project).subtasks).toEqual([
      { id: 'server-id', title: 'Design', done: true },
      { id: null, title: 'SSO', done: false },
    ]);
  });
});
