import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import type { MeResponse } from '@/services/api/authApi';
import { modulesApi } from '@/services/api/modulesApi';
import { useModulesStore } from './modules';
import { useSessionStore } from './session';

const user = (id: string): MeResponse => ({
  id,
  email: `${id}@example.com`,
  firstName: null,
  displayName: null,
  language: 'fr',
  theme: 'MIDNIGHT',
  themeStyles: {},
});

describe('modules activés', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    useSessionStore().user = user('u1');
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('lit l’état une seule fois par compte', async () => {
    const list = vi.spyOn(modulesApi, 'list').mockResolvedValue([{ id: 'GARAGE', enabled: false }]);
    const modules = useModulesStore();

    await Promise.all([modules.ensureLoaded(), modules.ensureLoaded()]);
    await modules.ensureLoaded();

    expect(modules.isEnabled('GARAGE')).toBe(false);
    expect(modules.isEnabled('TASKS')).toBe(true);
    expect(list).toHaveBeenCalledOnce();
  });

  it('ne garde pas les choix du compte précédent', async () => {
    vi.spyOn(modulesApi, 'list')
      .mockResolvedValueOnce([{ id: 'GARAGE', enabled: false }])
      .mockResolvedValueOnce([{ id: 'GARAGE', enabled: true }]);
    const modules = useModulesStore();
    await modules.ensureLoaded();

    useSessionStore().user = user('u2');
    await modules.ensureLoaded();

    expect(modules.isEnabled('GARAGE')).toBe(true);
  });

  it('laisse tout activé si l’état ne peut pas être lu', async () => {
    vi.spyOn(modulesApi, 'list').mockRejectedValue(new Error('panne'));
    const modules = useModulesStore();

    await modules.ensureLoaded();

    expect(modules.isEnabled('GARAGE')).toBe(true);
  });
});
