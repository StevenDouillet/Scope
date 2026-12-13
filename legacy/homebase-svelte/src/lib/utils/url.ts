const URL_LIKE = /^(https?:\/\/)?[\w-]+(\.[\w-]+)+(:\d+)?(\/\S*)?$/i;

export const looksLikeUrl = (input: string): boolean =>
  !input.includes(' ') && URL_LIKE.test(input);

/** Ajoute https:// si aucun schéma n'est présent. */
export const normalizeUrl = (input: string): string => {
  const trimmed = input.trim();
  return /^[a-z][a-z\d+.-]*:\/\//i.test(trimmed) ? trimmed : `https://${trimmed}`;
};

export const hostOf = (url: string): string => {
  try {
    return new URL(url).hostname.replace(/^www\./, '');
  } catch {
    return url;
  }
};

export const searchUrl = (query: string): string =>
  looksLikeUrl(query)
    ? normalizeUrl(query)
    : `https://www.google.com/search?q=${encodeURIComponent(query)}`;
