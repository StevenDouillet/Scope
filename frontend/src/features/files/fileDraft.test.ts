import { afterEach, describe, expect, it, vi } from 'vitest';
import { filesApi } from '@/services/api/filesApi';
import { localDraft, storedDrafts, uploadDrafts } from './fileDraft';
import { fitWithin } from './imageFile';

const stored = (id: string) => ({ id, name: `${id}.pdf`, contentType: 'application/pdf', size: 1 });
const pdf = (name: string) => localDraft(new File(['x'], name, { type: 'application/pdf' }));

describe('fichiers d’une saisie', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('n’envoie que les nouveaux fichiers et garde l’ordre', async () => {
    const upload = vi.spyOn(filesApi, 'upload').mockResolvedValue(stored('b'));

    const ids = await uploadDrafts([pdf('b.pdf'), ...storedDrafts([stored('a')])]);

    expect(ids).toEqual(['b', 'a']);
    expect(upload).toHaveBeenCalledOnce();
  });

  it('après un échec, ne renvoie pas ceux qui sont déjà passés', async () => {
    const upload = vi
      .spyOn(filesApi, 'upload')
      .mockResolvedValueOnce(stored('a'))
      .mockRejectedValueOnce(new Error('panne'))
      .mockResolvedValueOnce(stored('b'));
    const drafts = [pdf('a.pdf'), pdf('b.pdf')];

    await expect(uploadDrafts(drafts)).rejects.toThrow('panne');

    await expect(uploadDrafts(drafts)).resolves.toEqual(['a', 'b']);
    expect(upload).toHaveBeenCalledTimes(3);
  });

  it('réduit une grande photo sans agrandir une petite', () => {
    expect(fitWithin(1600, 4000, 3000)).toEqual({ width: 1600, height: 1200 });
    expect(fitWithin(1600, 800, 600)).toEqual({ width: 800, height: 600 });
  });
});
