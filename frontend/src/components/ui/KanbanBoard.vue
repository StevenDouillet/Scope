<script setup lang="ts" generic="T extends { id: string }, S extends string">
import { computed, ref } from 'vue';
import { t } from '@/i18n';
import type { KanbanColumn } from './kanban';

/**
 * Kanban générique sur le statut : une colonne par statut, glisser-déposer
 * natif entre colonnes. La carte est fournie par l'emplacement `card`.
 * Le glisser ne démarre pas depuis un champ, un bouton ou un lien.
 *
 * Sur mobile, une seule colonne est affichée à la fois, choisie par des onglets.
 * Sur écran tactile (sans glisser-déposer fiable), `movePicker` ajoute sous chaque
 * carte une liste « Déplacer vers » qui émet le même événement `move`.
 */

const props = defineProps<{
  columns: readonly KanbanColumn<S>[];
  items: readonly T[];
  statusOf: (item: T) => S;
  /** Texte d'une colonne vide (par défaut « Glisse une carte ici »). */
  empty?: string;
  /**
   * Ajoute la liste « Déplacer vers » sous chaque carte sur écran tactile, pour les
   * cartes qui n'ont pas déjà leur propre choix de statut.
   */
  movePicker?: boolean;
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

/**
 * Colonne affichée sur mobile : celle choisie par l'utilisateur, sinon la première
 * qui contient des cartes.
 */
const selected = ref<S | null>(null);
const shown = computed(
  () =>
    selected.value ??
    props.columns.find((column) => byColumn.value.get(column.value)?.length)?.value ??
    props.columns[0]?.value ??
    null,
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

/** Liste « Déplacer vers » des écrans tactiles. */
function onMoveSelect(event: Event, id: string): void {
  const select = event.target;
  if (!(select instanceof HTMLSelectElement)) return;
  const status = props.columns.find((column) => column.value === select.value)?.value;
  const item = props.items.find((candidate) => candidate.id === id);
  if (status && item && props.statusOf(item) !== status) emit('move', id, status);
}

function onDragEnd(): void {
  dragId.value = null;
  over.value = null;
}
</script>

<template>
  <div class="kanban">
    <div class="board__tabs" role="tablist" :aria-label="t('kanban.columns')">
      <button
        v-for="column in columns"
        :key="column.value"
        type="button"
        role="tab"
        class="board__tab"
        :class="{ 'board__tab--on': shown === column.value }"
        :aria-selected="shown === column.value"
        @click="selected = column.value"
      >
        <i :style="{ background: column.color }"></i>{{ column.label }}
        <span class="tabular">{{ byColumn.get(column.value)?.length ?? 0 }}</span>
      </button>
    </div>
    <div class="board" :style="{ '--columns': columns.length }">
      <section
        v-for="column in columns"
        :key="column.value"
        class="column"
        :class="{
          'column--over': over === column.value && dragId !== null,
          'column--shown': shown === column.value,
        }"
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
            <label v-if="movePicker" class="column__move">
              <span aria-hidden="true">⇄</span>
              <select
                :value="column.value"
                :aria-label="t('kanban.moveTo')"
                @change="onMoveSelect($event, item.id)"
              >
                <option v-for="target in columns" :key="target.value" :value="target.value">
                  {{ target.label }}
                </option>
              </select>
            </label>
          </div>
          <p v-if="!byColumn.get(column.value)?.length" class="column__placeholder">
            <template v-if="empty">{{ empty }}</template>
            <template v-else>
              <span class="column__placeholder-drop">{{ t('kanban.dropHere') }}</span>
              <span class="column__placeholder-touch">{{ t('kanban.noCards') }}</span>
            </template>
          </p>
        </div>
      </section>
    </div>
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

// Onglets de colonnes et liste « Déplacer vers » : mobile et tactile seulement.
.board__tabs,
.column__move {
  display: none;
}

@include below($breakpoint-mobile) {
  .board__tabs {
    display: flex;
    gap: $space-6;
    margin-bottom: $space-12;
    overflow-x: auto;
    scrollbar-width: none;
  }

  .board__tab {
    display: flex;
    align-items: center;
    gap: $space-6;
    flex-shrink: 0;
    min-height: $touch-target-size;
    padding: $space-6 $space-12;
    font-size: $font-size-13;
    color: var(--color-text-secondary);
    white-space: nowrap;

    i {
      width: $status-dot-size;
      height: $status-dot-size;
      border-radius: $radius-round;
    }

    span {
      font-size: $font-size-11;
      color: var(--color-text-muted);
    }
  }

  .board__tab--on {
    background: var(--sidebar-active-item-background);
    border-color: var(--color-primary);
    color: var(--color-primary-light);
  }

  .board {
    display: block;
    overflow: visible;
  }

  .column {
    display: none;
    min-height: 0;
    padding: 0;
    background: none;
    border: 0;
  }

  .column--shown {
    display: block;
  }

  // Le titre de colonne est déjà dans l'onglet.
  .column__header {
    display: none;
  }
}

.column__placeholder-touch {
  display: none;
}

@include touch {
  .column__card {
    cursor: default;
  }

  // Pas de glisser-déposer au doigt : la colonne vide le dit simplement.
  .column__placeholder-drop {
    display: none;
  }

  .column__placeholder-touch {
    display: inline;
  }

  // Petite pastille sous la carte : « ⇄ À faire ▾ ».
  .column__move {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: $space-4;
    margin: $space-4 $space-2 0 0;
    font-size: $font-size-12;
    color: var(--color-text-muted);

    // 16 px : en dessous, iOS zoome la page à l'ouverture de la liste.
    select {
      padding: 0 $space-6;
      font-size: $font-size-16;
      color: var(--color-text-secondary);
      background: transparent;
      border-color: var(--color-border);
      border-radius: $radius-xs;
    }
  }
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
