import { describe, expect, it } from 'vitest';
import { createMemoryHistory, createRouter } from 'vue-router';
import { routes } from './routes';

describe('routes', () => {
  it.each([
    ['/meteo', '/weather'],
    ['/taches', '/tasks'],
    ['/projets', '/projects'],
    ['/emploi', '/job-search'],
    ['/raccourcis', '/shortcuts'],
    ['/inconnue', '/'],
  ])('redirige l’ancien chemin %s vers %s', async (from, to) => {
    const router = createRouter({ history: createMemoryHistory(), routes });

    await router.push(from);

    expect(router.currentRoute.value.path).toBe(to);
  });
});
