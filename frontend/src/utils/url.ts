/** Ajoute `https://` si aucun schéma n'est présent. */
export function normalizeUrl(input: string): string {
  const trimmed = input.trim();
  return /^[a-z][a-z\d+.-]*:\/\//i.test(trimmed) ? trimmed : `https://${trimmed}`;
}

/** Nom d'hôte sans `www.` ; l'URL telle quelle si elle n'est pas analysable. */
export function hostOf(url: string): string {
  try {
    return new URL(url).hostname.replace(/^www\./, '');
  } catch {
    return url;
  }
}

const URL_LIKE = /^(https?:\/\/)?[\w-]+(\.[\w-]+)+(:\d+)?(\/\S*)?$/i;

/** Saisie qui ressemble à une adresse (« github.com », « https://… »), sans espace. */
export const looksLikeUrl = (input: string): boolean =>
  !input.includes(' ') && URL_LIKE.test(input);

/** Barre de recherche : adresse ouverte directement, sinon recherche Google. */
export const searchUrl = (query: string): string =>
  looksLikeUrl(query)
    ? normalizeUrl(query)
    : `https://www.google.com/search?q=${encodeURIComponent(query)}`;
