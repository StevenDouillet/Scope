/** Étiquette d'un élément, telle que renvoyée par l'API. */
export interface Tag {
  /** Clé normalisée (minuscules, sans accents), utilisée pour filtrer. */
  key: string;
  /** Libellé affiché. */
  label: string;
}

/** Étiquette présente chez l'utilisateur, avec son nombre d'éléments. */
export interface TagCount extends Tag {
  count: number;
}

const TAG_HUES = [262, 210, 32, 150, 330, 190, 0, 95] as const;

/**
 * Teinte stable d'une étiquette : la même couleur partout et sur tous les appareils
 * (port de `tagHue` de l'application existante).
 */
export function tagHue(key: string): number {
  let hash = 0;
  for (const char of key) hash = (hash * 31 + (char.codePointAt(0) ?? 0)) >>> 0;
  return TAG_HUES[hash % TAG_HUES.length] ?? TAG_HUES[0];
}

/** Garde les éléments portant l'étiquette active (tous si aucune). */
export function filterByTag<T extends { tags: readonly Tag[] }>(
  items: readonly T[],
  active: string | null,
): T[] {
  return active ? items.filter((item) => item.tags.some((tag) => tag.key === active)) : [...items];
}
