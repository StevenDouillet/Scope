import { http } from './httpClient';

/** Fichier enregistré sur le compte : image ou PDF. */
export interface StoredFile {
  id: string;
  name: string;
  contentType: string;
  size: number;
}

export const isImage = (file: StoredFile): boolean => file.contentType.startsWith('image/');

export const filesApi = {
  upload(file: Blob, name: string): Promise<StoredFile> {
    const form = new FormData();
    form.append('file', file, name);
    return http.post<StoredFile>('/files', form);
  },
  /** Contenu du fichier. Le jeton est requis : une simple balise `img` ne peut pas le lire. */
  content: (id: string, signal?: AbortSignal) => http.getBlob(`/files/${id}/content`, { signal }),
};
