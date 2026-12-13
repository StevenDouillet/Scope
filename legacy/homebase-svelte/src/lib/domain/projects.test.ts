import { describe, expect, it } from 'vitest';
import { createProject, createSubtask, projectProgress, sortProjects } from './projects';

describe('projects', () => {
  it('calcule la progression des sous-tâches', () => {
    const p = createProject('Dash', [createSubtask('a', true), createSubtask('b')]);
    expect(projectProgress(p)).toEqual({ done: 1, total: 2, percent: 50 });
    expect(projectProgress(createProject('Vide')).percent).toBe(0);
  });

  it('trie : en cours, idées, en pause, finis', () => {
    const list = [
      createProject('d', [], 1, 'done'),
      createProject('i', [], 2, 'idea'),
      createProject('a', [], 3, 'active'),
      createProject('p', [], 4, 'paused'),
    ];
    expect(sortProjects(list).map((p) => p.text)).toEqual(['a', 'i', 'p', 'd']);
  });
});
