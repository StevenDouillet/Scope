import { describe, expect, it } from 'vitest';
import { createMemoryHistory, createRouter } from 'vue-router';
import { routes } from './routes';

describe('routes', () => {
  it("ramène un chemin inconnu à la vue d'ensemble", async () => {
    const router = createRouter({ history: createMemoryHistory(), routes });

    await router.push('/inconnue');

    expect(router.currentRoute.value.path).toBe('/');
  });
});
