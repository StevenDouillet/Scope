import { filesApi, type StoredFile } from '@/services/api/filesApi';
import { prepareFile } from './imageFile';

/** Fichier d'une saisie en cours : déjà enregistré, ou choisi et envoyé à l'enregistrement. */
export interface FileDraft {
  key: string;
  name: string;
  image: boolean;
  stored: StoredFile | null;
  local: File | null;
}

let sequence = 0;

export const storedDrafts = (files: readonly StoredFile[]): FileDraft[] =>
  files.map((file) => ({
    key: file.id,
    name: file.name,
    image: file.contentType.startsWith('image/'),
    stored: file,
    local: null,
  }));

export function localDraft(file: File): FileDraft {
  sequence += 1;
  return {
    key: `local-${String(sequence)}`,
    name: file.name,
    image: file.type.startsWith('image/'),
    stored: null,
    local: file,
  };
}

/**
 * Envoie les fichiers pas encore enregistrés, un par un, et renvoie tous les identifiants
 * dans l'ordre. L'envoi n'a lieu qu'à l'enregistrement : une saisie annulée ne laisse aucun
 * fichier. Après un échec, une nouvelle tentative ne renvoie pas ceux qui sont passés.
 */
export async function uploadDrafts(drafts: readonly FileDraft[]): Promise<string[]> {
  const ids: string[] = [];
  for (const draft of drafts) {
    if (!draft.stored && draft.local) {
      const { blob, name } = await prepareFile(draft.local);
      draft.stored = await filesApi.upload(blob, name);
    }
    if (draft.stored) ids.push(draft.stored.id);
  }
  return ids;
}
