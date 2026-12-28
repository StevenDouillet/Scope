/** Plus grand côté d'une photo enregistrée : nette en grand écran, légère à stocker. */
const MAX_PHOTO_SIZE = 1600;
const PHOTO_QUALITY = 0.85;

/** Dimensions réduites pour tenir dans `max`, sans jamais agrandir. */
export function fitWithin(max: number, width: number, height: number) {
  const scale = Math.min(1, max / Math.max(width, height));
  return { width: Math.round(width * scale), height: Math.round(height * scale) };
}

async function decode(file: Blob): Promise<HTMLImageElement> {
  const url = URL.createObjectURL(file);
  try {
    const image = new Image();
    image.src = url;
    await image.decode();
    return image;
  } finally {
    URL.revokeObjectURL(url);
  }
}

/**
 * Prépare un fichier à l'envoi : une photo est réduite et convertie en JPEG (les données de
 * prise de vue, position comprise, ne sont donc pas envoyées). Un PDF, ou une image que le
 * navigateur ne sait pas lire, part tel quel : le serveur décide s'il l'accepte.
 */
export async function prepareFile(file: File): Promise<{ blob: Blob; name: string }> {
  const original = { blob: file, name: file.name };
  if (!file.type.startsWith('image/')) return original;
  try {
    const image = await decode(file);
    const { width, height } = fitWithin(MAX_PHOTO_SIZE, image.naturalWidth, image.naturalHeight);
    const canvas = document.createElement('canvas');
    canvas.width = width;
    canvas.height = height;
    const context = canvas.getContext('2d');
    if (!context) return original;
    context.fillStyle = '#fff'; // une image transparente deviendrait noire en JPEG
    context.fillRect(0, 0, width, height);
    context.imageSmoothingQuality = 'high';
    context.drawImage(image, 0, 0, width, height);
    const blob = await new Promise<Blob | null>((resolve) => {
      canvas.toBlob(resolve, 'image/jpeg', PHOTO_QUALITY);
    });
    return blob ? { blob, name: file.name.replace(/\.[^.]+$/, '') + '.jpg' } : original;
  } catch {
    return original;
  }
}
