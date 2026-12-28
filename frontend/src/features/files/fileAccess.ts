import { filesApi, type StoredFile } from '@/services/api/filesApi';

/** Temps laissé au navigateur pour lire le fichier avant de le libérer. */
const RELEASE_DELAY_MS = 60_000;

/** Charge un fichier privé et donne une adresse locale, valable une minute. */
export async function urlOf(file: StoredFile): Promise<string> {
  const url = URL.createObjectURL(await filesApi.content(file.id));
  setTimeout(() => {
    URL.revokeObjectURL(url);
  }, RELEASE_DELAY_MS);
  return url;
}

export function saveAs(url: string, name: string): void {
  const link = document.createElement('a');
  link.href = url;
  link.download = name;
  link.click();
}

/** Enregistre un fichier sur l'appareil. */
export async function downloadFile(file: StoredFile): Promise<void> {
  saveAs(await urlOf(file), file.name);
}
