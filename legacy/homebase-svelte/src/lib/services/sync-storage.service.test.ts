import { beforeEach, describe, expect, it } from 'vitest';
import { fakeBrowser } from 'wxt/testing/fake-browser';
import { chunkList, syncStorage } from './sync-storage.service';

describe('chunkList', () => {
  it('renvoie un seul morceau vide pour une liste vide', () => {
    expect(chunkList([])).toEqual([[]]);
  });

  it('découpe sans dépasser la taille maximale', () => {
    const items = Array.from({ length: 50 }, (_, i) => ({ id: i, text: 'x'.repeat(100) }));
    const chunks = chunkList(items, 1000);
    expect(chunks.length).toBeGreaterThan(1);
    expect(chunks.flat()).toEqual(items);
    for (const c of chunks)
      expect(new TextEncoder().encode(JSON.stringify(c)).length).toBeLessThanOrEqual(1000);
  });
});

describe('syncStorage', () => {
  beforeEach(() => fakeBrowser.reset());

  it('renvoie null pour une liste jamais enregistrée', async () => {
    expect(await syncStorage.getList('hb_tasks')).toBeNull();
  });

  it('relit une liste découpée en plusieurs morceaux', async () => {
    const items = Array.from({ length: 200 }, (_, i) => ({
      id: String(i),
      text: 'tâche '.repeat(10),
    }));
    await syncStorage.setList('hb_tasks', items);
    const raw = await fakeBrowser.storage.sync.get('hb_tasks_n');
    expect(raw.hb_tasks_n).toBeGreaterThan(1);
    expect(await syncStorage.getList('hb_tasks')).toEqual(items);
  });

  it('supprime les morceaux obsolètes quand la liste rétrécit', async () => {
    const big = Array.from({ length: 200 }, (_, i) => ({ id: String(i), text: 'x'.repeat(80) }));
    await syncStorage.setList('hb_tasks', big);
    await syncStorage.setList('hb_tasks', [{ id: 'a', text: 'seule' }]);
    const all = await fakeBrowser.storage.sync.get(null);
    expect(Object.keys(all).sort()).toEqual(['hb_tasks_0', 'hb_tasks_n']);
    expect(await syncStorage.getList('hb_tasks')).toEqual([{ id: 'a', text: 'seule' }]);
  });

  it('enregistre et relit un objet', async () => {
    await syncStorage.setObject('hb_settings', { baseName: 'Steven HQ' });
    expect(await syncStorage.getObject('hb_settings')).toEqual({ baseName: 'Steven HQ' });
  });
});
