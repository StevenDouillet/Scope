import { buildTagIndex, tagHue, type TagIndex } from '../domain/tags';

/**
 * Étiquettes communes aux tâches et aux projets. Les textes sont fournis par
 * `tagsStore.sources` (branché dans App) pour éviter une dépendance circulaire.
 */
class TagsStore {
  sources = $state<() => string[]>(() => []);
  /** Étiquette sélectionnée (clé normalisée) ou `null`. */
  active = $state<string | null>(null);

  readonly index: TagIndex = $derived(buildTagIndex(this.sources()));

  /** Étiquettes présentes, triées par nombre d'éléments. */
  readonly all = $derived.by(() => {
    // Map locale, recréée à chaque calcul : pas besoin de réactivité.
    // eslint-disable-next-line svelte/prefer-svelte-reactivity
    const counts = new Map<string, number>();
    for (const text of this.sources())
      for (const key of this.index.of(text)) counts.set(key, (counts.get(key) ?? 0) + 1);
    return [...counts]
      .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]))
      .map(([key, count]) => ({ key, count, label: this.label(key), hue: tagHue(key) }));
  });

  of(text: string): { key: string; label: string; hue: number }[] {
    return this.index.of(text).map((key) => ({ key, label: this.label(key), hue: tagHue(key) }));
  }

  label(key: string): string {
    return this.index.labels.get(key) ?? key;
  }

  filter<T extends { text: string }>(items: readonly T[]): T[] {
    const active = this.active;
    return active ? items.filter((i) => this.index.of(i.text).includes(active)) : [...items];
  }

  toggle(key: string): void {
    this.active = this.active === key ? null : key;
  }
}

export const tagsStore = new TagsStore();
