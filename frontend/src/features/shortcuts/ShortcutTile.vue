<script setup lang="ts">
import { computed, ref } from 'vue';
import { platform } from '@/platform/platformAdapter';
import type { Shortcut } from '@/services/api/shortcutsApi';
import { t } from '@/i18n';
import { hostOf } from '@/utils/url';
import { pad2 } from '@/utils/date';
import { initialsOf } from './shortcuts';

const props = defineProps<{
  shortcut: Shortcut;
  index: number;
  /** Mode Modifier : suppression et glisser-déposer, liens désactivés. */
  editing: boolean;
}>();

const emit = defineEmits<{
  remove: [];
  dragStart: [];
  drop: [];
}>();

const iconFailed = ref(false);
const dragging = ref(false);
const iconUrl = computed(() => platform().faviconUrl(props.shortcut.url));

function onClick(event: MouseEvent): void {
  if (props.editing) event.preventDefault();
}

function onDragStart(): void {
  dragging.value = true;
  emit('dragStart');
}

function onDragOver(event: DragEvent): void {
  if (props.editing) event.preventDefault();
}

function onRemove(event: MouseEvent): void {
  event.preventDefault();
  emit('remove');
}
</script>

<template>
  <a
    class="tile"
    :class="{ 'tile--editing': editing, 'tile--dragging': dragging }"
    :href="shortcut.url"
    :draggable="editing"
    @click="onClick"
    @dragstart="onDragStart"
    @dragend="dragging = false"
    @dragover="onDragOver"
    @drop.prevent="emit('drop')"
  >
    <div class="tile__top">
      <div class="tile__avatar">
        <template v-if="iconFailed || !iconUrl">{{ initialsOf(shortcut.name) }}</template>
        <img v-else :src="iconUrl" alt="" @error="iconFailed = true" />
      </div>
      <button
        v-if="editing"
        type="button"
        class="tile__remove"
        :aria-label="t('shortcuts.deleteNamed', { name: shortcut.name })"
        @click="onRemove"
      >
        ✕
      </button>
      <span v-else class="tag tile__index">{{ pad2(index + 1) }}</span>
    </div>
    <h3>{{ shortcut.name }}</h3>
    <small>{{ hostOf(shortcut.url) }}</small>
    <small class="tile__go">{{ editing ? t('shortcuts.dragToMove') : t('shortcuts.open') }}</small>
  </a>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.tile {
  @include tint-cycle;

  display: block;
  padding: $space-16;
  background: var(--input-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  color: var(--color-text-primary);
  text-decoration: none;
  min-width: 0;

  &:hover {
    border-color: var(--color-primary);

    .tile__go {
      color: var(--color-primary-light);
    }
  }
}

.tile--editing {
  cursor: grab;
  border-style: dashed;
}

.tile--dragging {
  opacity: 0.4;
}

.tile__top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.tile__avatar {
  display: inline-grid;
  place-items: center;
  width: 37px;
  height: 37px;
  background: var(--tint, var(--avatar-background));
  color: var(--tint-ink, var(--avatar-text-color));
  border-radius: $radius-column;
  font-weight: $font-weight-bold;
  margin-bottom: $space-13;

  img {
    width: 18px;
    height: 18px;
  }
}

.tile__index {
  margin: 0;
}

h3 {
  margin: 0 0 $space-2;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

small {
  display: block;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.tile__go {
  margin-top: $space-10;
}

.tile__remove {
  padding: $space-4 $space-8;
  font-size: $font-size-12;
}
</style>
