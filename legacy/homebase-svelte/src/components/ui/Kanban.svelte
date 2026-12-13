<script lang="ts" generics="T extends { id: string }, S extends string">
  import type { Snippet } from 'svelte';

  interface Column {
    value: S;
    label: string;
    /** Couleur de la pastille d'en-tête (variable CSS ou couleur). */
    color: string;
  }

  interface Props {
    columns: readonly Column[];
    items: readonly T[];
    statusOf: (item: T) => S;
    onmove: (id: string, status: S) => void;
    card: Snippet<[T]>;
    /** Texte d'une colonne vide. */
    empty?: string;
  }

  let { columns, items, statusOf, onmove, card, empty = 'Glisse une carte ici' }: Props = $props();

  let dragId = $state<string | null>(null);
  let over = $state<S | null>(null);
  /** Empêche de démarrer un glisser depuis un champ (sélection de texte, menu…). */
  let blockDrag = false;

  const byColumn = $derived(
    new Map(columns.map((c) => [c.value, items.filter((i) => statusOf(i) === c.value)])),
  );

  function onpointerdown(e: PointerEvent) {
    blockDrag = !!(e.target as HTMLElement).closest('input, textarea, select, button, a');
  }

  function ondragstart(e: DragEvent, id: string) {
    if (blockDrag) {
      e.preventDefault();
      return;
    }
    dragId = id;
    e.dataTransfer?.setData('text/plain', id);
    if (e.dataTransfer) e.dataTransfer.effectAllowed = 'move';
  }

  function ondrop(e: DragEvent, status: S) {
    e.preventDefault();
    const id = dragId ?? e.dataTransfer?.getData('text/plain');
    const item = items.find((i) => i.id === id);
    if (item && statusOf(item) !== status) onmove(item.id, status);
    dragId = over = null;
  }

  function ondragleave(e: DragEvent) {
    const next = e.relatedTarget as Node | null;
    if (!next || !(e.currentTarget as HTMLElement).contains(next)) over = null;
  }
</script>

<div class="board" style:--cols={columns.length}>
  {#each columns as col (col.value)}
    {@const list = byColumn.get(col.value) ?? []}
    <section
      class="col"
      class:over={over === col.value && dragId !== null}
      aria-label={col.label}
      ondragover={(e) => {
        e.preventDefault();
        over = col.value;
      }}
      {ondragleave}
      ondrop={(e) => ondrop(e, col.value)}
    >
      <header>
        <i style:background={col.color}></i>
        <h3>{col.label}</h3>
        <span class="count tabular">{list.length}</span>
      </header>
      <div class="cards">
        {#each list as item (item.id)}
          <div
            class="card-wrap"
            class:dragging={dragId === item.id}
            draggable="true"
            role="listitem"
            {onpointerdown}
            ondragstart={(e) => ondragstart(e, item.id)}
            ondragend={() => (dragId = over = null)}
          >
            {@render card(item)}
          </div>
        {:else}
          <p class="placeholder">{empty}</p>
        {/each}
      </div>
    </section>
  {/each}
</div>

<style>
  .board {
    display: grid;
    grid-template-columns: repeat(var(--cols), minmax(190px, 1fr));
    gap: 14px;
    overflow-x: auto;
    padding-bottom: 6px;
    align-items: start;
  }
  .col {
    background: var(--sidebar);
    border: 1px solid var(--line);
    border-radius: 12px;
    padding: 12px;
    min-height: 160px;
    transition:
      border-color 0.15s,
      background 0.15s;
  }
  .col.over {
    border-color: var(--accent);
    background: #161a33;
  }
  header {
    display: flex;
    align-items: center;
    gap: 8px;
    margin: 2px 4px 12px;
  }
  header i {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    flex-shrink: 0;
  }
  h3 {
    margin: 0;
    font-size: 13px;
    font-weight: 650;
    letter-spacing: 0.2px;
  }
  .count {
    margin-left: auto;
    font-size: 11px;
    padding: 1px 7px;
    border-radius: 5px;
    background: var(--tag);
    color: var(--tag-text);
  }
  .cards {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .card-wrap {
    cursor: grab;
  }
  .card-wrap:active {
    cursor: grabbing;
  }
  .card-wrap.dragging {
    opacity: 0.35;
  }
  .placeholder {
    margin: 0;
    padding: 18px 10px;
    border: 1px dashed var(--line-2);
    border-radius: 10px;
    text-align: center;
    font-size: 12px;
    color: var(--muted);
  }
</style>
