import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { shortcutsApi } from '@/services/api/shortcutsApi';
import { useToastStore } from '@/stores/toast';
import { useShortcuts } from './useShortcuts';

const stored = () => [
  { id: 'a', name: 'Gmail', url: 'https://mail.google.com' },
  { id: 'b', name: 'Agenda', url: 'https://calendar.google.com' },
];

describe('raccourcis de la page', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  it('réordonne tout de suite puis envoie le nouvel ordre', async () => {
    vi.spyOn(shortcutsApi, 'list').mockImplementation(() => Promise.resolve(stored()));
    const reorder = vi.spyOn(shortcutsApi, 'reorder').mockImplementation(() => {
      expect(page.shortcuts.value.map((s) => s.id)).toEqual(['b', 'a']);
      return Promise.resolve([]);
    });
    const page = useShortcuts();
    await page.load();

    await page.move('b', 'a');

    expect(reorder).toHaveBeenCalledWith(['b', 'a']);
  });

  it('n’appelle pas l’API si l’ordre ne change pas', async () => {
    vi.spyOn(shortcutsApi, 'list').mockResolvedValue(stored());
    const reorder = vi.spyOn(shortcutsApi, 'reorder');
    const page = useShortcuts();
    await page.load();

    await page.move('a', 'a');

    expect(reorder).not.toHaveBeenCalled();
  });

  it('ajoute un raccourci et confirme par un message', async () => {
    vi.spyOn(shortcutsApi, 'list').mockResolvedValue(stored());
    const create = vi
      .spyOn(shortcutsApi, 'create')
      .mockResolvedValue({ id: 'c', name: 'Claude', url: 'https://claude.ai' });
    const page = useShortcuts();
    await page.load();

    await page.add(' Claude ', ' claude.ai ');

    expect(create).toHaveBeenCalledWith('Claude', 'claude.ai');
    expect(useToastStore().message).toBe('Raccourci « Claude » ajouté');
  });
});
