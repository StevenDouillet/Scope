import { describe, expect, it } from 'vitest';
import type { SubtaskStatus } from '@/services/api/projectsApi';
import { openStepCount, remainingSteps } from './projectSteps';

const step = (id: string, status: SubtaskStatus) => ({ id, title: id, status });

describe('étapes d’un projet', () => {
  it('résume et compte le travail restant', () => {
    const steps = [step('a', 'ACTIVE'), step('b', 'TODO'), step('c', 'TODO'), step('d', 'DONE')];

    expect(remainingSteps(steps)).toBe('2 à faire · 1 en cours');
    expect(openStepCount(steps)).toBe(3);
  });

  it('ne dit rien quand tout est terminé', () => {
    expect(remainingSteps([step('d', 'DONE')])).toBeNull();
  });
});
