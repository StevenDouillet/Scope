/**
 * Étiquettes déduites automatiquement du texte, sans configuration :
 *  - `#mot` explicite n'importe où ;
 *  - premier mot partagé par au moins 2 éléments (« Site … », « TT … », « Kdo … ») ;
 *  - une étiquette ainsi connue est aussi reconnue ailleurs dans le texte (« Montage pneu audi tt »).
 * Les verbes d'action (« Check », « Préparer »…) sont ignorés.
 */

const VERB_STOPLIST = new Set(['check', 'remove', 'fix', 'add', 'buy', 'call', 'test', 'go']);
const MIN_OCCURRENCES = 2;

const norm = (word: string): string =>
  word
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase();

const words = (text: string): string[] => text.match(/#?[\p{L}\p{N}]+/gu) ?? [];

/** Infinitifs français (er/ir/re) : « Faire », « Prendre », « Chercher »… */
const looksLikeVerb = (w: string): boolean =>
  VERB_STOPLIST.has(w) || (w.length > 4 && /(er|ir|re)$/.test(w));

const isTagCandidate = (word: string): boolean => {
  const w = norm(word);
  return w.length >= 2 && !/^\d+$/.test(w) && !looksLikeVerb(w);
};

export interface TagIndex {
  /** Clé normalisée → libellé affiché (casse la plus fréquente). */
  labels: Map<string, string>;
  /** Étiquettes (clés normalisées) d'un texte. */
  of(text: string): string[];
}

export function buildTagIndex(texts: readonly string[]): TagIndex {
  const counts = new Map<string, number>();
  const casings = new Map<string, Map<string, number>>();

  const note = (key: string, label: string) => {
    counts.set(key, (counts.get(key) ?? 0) + 1);
    const c = casings.get(key) ?? new Map<string, number>();
    c.set(label, (c.get(label) ?? 0) + 1);
    casings.set(key, c);
  };

  for (const text of texts) {
    const first = words(text)[0];
    if (first && !first.startsWith('#') && isTagCandidate(first)) note(norm(first), first);
  }

  const known = new Set([...counts].filter(([, n]) => n >= MIN_OCCURRENCES).map(([k]) => k));
  const labels = new Map<string, string>();
  for (const key of known) {
    const best = [...(casings.get(key) ?? [])].sort((a, b) => b[1] - a[1])[0];
    labels.set(key, best?.[0] ?? key);
  }

  const of = (text: string): string[] => {
    const found: string[] = [];
    for (const word of words(text)) {
      const explicit = word.startsWith('#');
      const key = norm(explicit ? word.slice(1) : word);
      if (!key) continue;
      if (explicit && !labels.has(key)) labels.set(key, word.slice(1));
      if ((explicit || known.has(key)) && !found.includes(key)) found.push(key);
    }
    return found;
  };

  return { labels, of };
}

const TAG_HUES = [262, 210, 32, 150, 330, 190, 0, 95];

/** Teinte stable par étiquette (même couleur partout, sur tous les PC). */
export function tagHue(key: string): number {
  let h = 0;
  for (const ch of key) h = (h * 31 + ch.charCodeAt(0)) >>> 0;
  return TAG_HUES[h % TAG_HUES.length] ?? 262;
}
