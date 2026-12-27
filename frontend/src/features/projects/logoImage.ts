/** Côté du logo enregistré, en pixels : net sur un écran haute densité, léger à stocker. */
const LOGO_SIZE = 128;

/** Place une image dans un carré sans la déformer, centrée. */
export function containIn(size: number, width: number, height: number) {
  // Un SVG peut ne pas annoncer de dimensions : il est alors traité comme un carré.
  const [w, h] = width > 0 && height > 0 ? [width, height] : [size, size];
  const scale = size / Math.max(w, h);
  return {
    x: (size - w * scale) / 2,
    y: (size - h * scale) / 2,
    width: w * scale,
    height: h * scale,
  };
}

/**
 * Réduit l'image choisie en un PNG carré de 128 pixels, fond transparent conservé.
 * Un SVG est converti en pixels : aucun contenu actif n'est envoyé au serveur.
 *
 * @returns L'image en « data URL », prête à être enregistrée.
 * @throws Si le fichier n'est pas une image lisible par le navigateur.
 */
export async function readLogo(file: File): Promise<string> {
  const url = URL.createObjectURL(file);
  try {
    const image = new Image();
    image.src = url;
    await image.decode();
    const canvas = document.createElement('canvas');
    canvas.width = LOGO_SIZE;
    canvas.height = LOGO_SIZE;
    const context = canvas.getContext('2d');
    if (!context) throw new Error('Canvas indisponible');
    context.imageSmoothingQuality = 'high';
    const box = containIn(LOGO_SIZE, image.naturalWidth, image.naturalHeight);
    context.drawImage(image, box.x, box.y, box.width, box.height);
    return canvas.toDataURL('image/png');
  } finally {
    URL.revokeObjectURL(url);
  }
}
