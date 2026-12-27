<script setup lang="ts">
import { nextTick, ref, useTemplateRef } from 'vue';
import { t } from '@/i18n';
import type { Subtask } from '@/services/api/projectsApi';
import { SUBTASK_TITLE_MAX_LENGTH } from './projectStatuses';

const props = defineProps<{ step: Subtask }>();

const emit = defineEmits<{
  toggleDone: [];
  rename: [title: string];
  remove: [];
}>();

const editing = ref(false);
const draft = ref('');
const editInput = useTemplateRef<HTMLInputElement>('editInput');

async function startEditing(): Promise<void> {
  draft.value = props.step.title;
  editing.value = true;
  await nextTick();
  editInput.value?.focus();
  editInput.value?.select();
}

function commit(): void {
  if (!editing.value) return;
  editing.value = false;
  if (draft.value.trim() !== props.step.title) emit('rename', draft.value);
}
</script>

<template>
  <article class="step" :class="{ 'step--done': step.status === 'DONE' }">
    <input
      type="checkbox"
      :checked="step.status === 'DONE'"
      :aria-label="step.status === 'DONE' ? t('tasks.reopen') : t('tasks.complete')"
      @change="emit('toggleDone')"
    />
    <input
      v-if="editing"
      ref="editInput"
      v-model="draft"
      class="step__edit"
      :aria-label="t('projects.board.cardTitle')"
      :maxlength="SUBTASK_TITLE_MAX_LENGTH"
      @blur="commit"
      @keydown.enter="commit"
      @keydown.esc="editing = false"
    />
    <span v-else class="step__text" :title="t('common.doubleClickToEdit')" @dblclick="startEditing">
      {{ step.title }}
    </span>
    <div v-if="!editing" class="step__buttons">
      <button type="button" :aria-label="t('common.edit')" @click="startEditing">✎</button>
      <button type="button" :aria-label="t('common.delete')" @click="emit('remove')">✕</button>
    </div>
  </article>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.step {
  display: flex;
  align-items: flex-start;
  gap: $space-10;
  padding: $space-11 $space-12;
  background: var(--input-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-column;

  &:hover {
    border-color: var(--color-border-stronger);
  }

  input[type='checkbox'] {
    margin-top: $space-2;
  }
}

.step__text {
  flex: 1;
  min-width: 0;
  font-size: $font-size-14;
  word-break: break-word;
  cursor: text;

  .step--done & {
    color: var(--color-text-muted);
    text-decoration: line-through;
  }
}

.step__edit {
  flex: 1;
  min-width: 0;
  padding: $space-4 $space-8;
  font-size: $font-size-14;
}

.step__buttons {
  display: flex;
  gap: $space-4;
  opacity: 0;
  transition: opacity $duration-base;

  .step:hover &,
  &:focus-within {
    opacity: 1;
  }

  button {
    padding: $space-2 $space-7;
    font-size: $font-size-11;
    border-radius: $radius-xs;
  }
}

// Écran tactile : pas de survol, les actions restent visibles et plus grandes.
@include touch {
  .step__buttons {
    opacity: 1;

    button {
      min-width: $touch-target-size - 8px;
      min-height: $touch-target-size - 8px;
      font-size: $font-size-13;
    }
  }
}
</style>
