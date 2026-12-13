<script setup lang="ts" generic="T extends { id: string }, S extends string">
import { computed, ref } from 'vue';
import { t } from '@/i18n';
import type { KanbanColumn } from './kanban';

/**
 * Kanban générique sur le statut : une colonne par statut, glisser-déposer
 * natif entre colonnes. La carte est fournie par l'emplacement `card`.
 * Le glisser ne démarre pas depuis un champ, un bouton ou un lien.
 */

const props = defineProps<{
  columns: readonly KanbanColumn<S>[];
  items: readonly T[];
  statusOf: (item: T) => S;
  /** Texte d'une colonne vide (par défaut « Glisse une carte ici »). */
  empty?: string;
}>();

const emit = defineEmits<{
  /** Carte déposée dans une autre colonne. */
  move: [id: string, status: S];
}>();

defineSlots<{
  card: (props: { item: T }) => unknown;
}>();

const dragId = ref<string | null>(null);
const over = ref<S | null>(null);
/** Empêche de démarrer un glisser depuis un champ ou un bouton (sélection, clic…). */
let blockDrag = false;

const byColumn = computed(
  () =>
    new Map(
      props.columns.map((column) => [
        column.value,
        props.items.filter((item) => props.statusOf(item) === column.value),
      ]),
    ),
);

function onPointerDown(event: PointerEvent): void {
  blockDrag =
    event.target instanceof Element &&
    event.target.closest('input, textarea, select, button, a') !== null;
}

function onDragStart(event: DragEvent, id: string): void {
  if (blockDrag) {
    event.preventDefault();
    return;
  }
  dragId.value = id;
  event.dataTransfer?.setData('text/plain', id);
  if (event.dataTransfer) event.dataTransfer.effectAllowed = 'move';
}

function onDragOver(event: DragEvent, status: S): void {
  event.preventDefault();
  over.value = status;
}

function onDragLeave(event: DragEvent): void {
  const next = event.relatedTarget;
  const column = event.currentTarget;
  if (!(next instanceof Node) || !(column instanceof Element) || !column.contains(next)) {
    over.value = null;
  }
}

function onDrop(event: DragEvent, status: S): void {
  event.preventDefault();
  const id = dragId.value ?? event.dataTransfer?.getData('text/plain');
  const item = props.items.find((candidate) => candidate.id === id);
  if (item && props.statusOf(item) !== status) emit('move', item.id, status);
  dragId.value = null;
  over.value = null;
}

function onDragEnd(): void {
  dragId.value = null;
  over.value = null;
}
</script>

<template>
  <div class="board" :style="{ '--columns': columns.length }">
    <section
      v-for="column in columns"
      :key="column.value"
      class="column"
      :class="{ 'column--over': over === column.value && dragId !== null }"
      :aria-label="column.label"
      @dragover="onDragOver($event, column.value)"
      @dragleave="onDragLeave"
      @drop="onDrop($event, column.value)"
    >
      <header class="column__header">
        <i :style="{ background: column.color }"></i>
        <h3>{{ column.label }}</h3>
        <span class="column__count tabular">{{ byColumn.get(column.value)?.length ?? 0 }}</span>
      </header>
      <div class="column__cards" role="list">
        <div
          v-for="item in byColumn.get(column.value)"
          :key="item.id"
          class="column__card"
          :class="{ 'column__card--dragging': dragId === item.id }"
          draggable="true"
          role="listitem"
          @pointerdown="onPointerDown"
          @dragstart="onDragStart($event, item.id)"
          @dragend="onDragEnd"
        >
          <slot name="card" :item="item" />
        </div>
        <p v-if="!byColumn.get(column.value)?.length" class="column__placeholder">
          {{ empty ?? t('kanban.dropHere') }}
        </p>
      </div>
    </section>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.board {
  display: grid;
  grid-template-columns: repeat(var(--columns), minmax($kanban-column-min-width, 1fr));
  gap: $space-14;
  overflow-x: auto;
  padding-bottom: $space-6;
  align-items: start;
}

.column {
  background: var(--sidebar-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  padding: $space-12;
  min-height: $kanban-column-min-height;
  transition:
    border-color $duration-base,
    background $duration-base;
}

.column--over {
  border-color: var(--color-primary);
  background: var(--kanban-drop-background);
}

.column__header {
  display: flex;
  align-items: center;
  gap: $space-8;
  margin: $space-2 $space-4 $space-12;

  i {
    width: $status-dot-size;
    height: $status-dot-size;
    border-radius: $radius-round;
    flex-shrink: 0;
  }

  h3 {
    margin: 0;
    font-size: $font-size-13;
    font-weight: $font-weight-strong;
    letter-spacing: 0.2px;
  }
}

.column__count {
  margin-left: auto;
  font-size: $font-size-11;
  padding: $space-1 $space-7;
  border-radius: $radius-xs;
  background: var(--tag-background);
  color: var(--tag-text-color);
}

.column__cards {
  display: flex;
  flex-direction: column;
  gap: $space-10;
}

.column__card {
  cursor: grab;

  &:active {
    cursor: grabbing;
  }
}

.column__card--dragging {
  opacity: 0.35;
}

.column__placeholder {
  margin: 0;
  padding: $space-18 $space-10;
  border: $border-width dashed var(--color-border-strong);
  border-radius: $radius-column;
  text-align: center;
  font-size: $font-size-12;
  color: var(--color-text-muted);
}
</style>
