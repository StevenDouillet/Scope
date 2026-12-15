<script setup lang="ts">
import { computed, nextTick, ref, useTemplateRef } from 'vue';
import DeadlineBadge from '@/components/ui/DeadlineBadge.vue';
import TagChip from '@/features/workitems/TagChip.vue';
import { t } from '@/i18n';
import type { Task } from '@/services/api/tasksApi';
import { TASK_TITLE_MAX_LENGTH } from './taskStatuses';

const props = defineProps<{
  task: Task;
  /** Étiquette filtrée, pour surligner la puce correspondante. */
  activeTag: string | null;
}>();

const emit = defineEmits<{
  toggleDone: [];
  togglePriority: [];
  rename: [title: string];
  edit: [];
  remove: [];
  toggleTag: [key: string];
}>();

const done = computed(() => props.task.status === 'DONE');
const editing = ref(false);
const draft = ref('');
const editInput = useTemplateRef<HTMLInputElement>('editInput');

/** Double-clic sur le texte : renommage en place. */
async function startEditing(): Promise<void> {
  draft.value = props.task.title;
  editing.value = true;
  await nextTick();
  editInput.value?.focus();
  editInput.value?.select();
}

function commit(): void {
  if (!editing.value) return;
  editing.value = false;
  emit('rename', draft.value);
}
</script>

<template>
  <article
    class="task"
    :class="{
      'task--done': done,
      'task--priority': task.priority,
      'task--dated': !!task.deadline && !done,
    }"
  >
    <div class="task__row">
      <input
        type="checkbox"
        :checked="done"
        :aria-label="done ? t('tasks.reopen') : t('tasks.complete')"
        @change="emit('toggleDone')"
      />
      <input
        v-if="editing"
        ref="editInput"
        v-model="draft"
        class="task__edit"
        :aria-label="t('tasks.titleLabel')"
        :maxlength="TASK_TITLE_MAX_LENGTH"
        @blur="commit"
        @keydown.enter="commit"
        @keydown.esc="editing = false"
      />
      <span
        v-else
        class="task__text"
        :title="t('common.doubleClickToEdit')"
        @dblclick="startEditing"
      >
        {{ task.title }}
      </span>
    </div>
    <div class="task__foot">
      <div class="task__tags">
        <DeadlineBadge v-if="task.deadline" :deadline="task.deadline" :muted="done" />
        <span v-if="task.priority" class="tag warn task__tag">{{ t('tasks.priority') }}</span>
        <TagChip
          v-for="tag in task.tags"
          :key="tag.key"
          :tag="tag"
          :active="activeTag === tag.key"
          @toggle="emit('toggleTag', $event)"
        />
      </div>
      <div class="task__buttons">
        <button
          type="button"
          class="task__priority"
          :class="{ 'task__priority--on': task.priority }"
          :title="task.priority ? t('tasks.removePriority') : t('tasks.markPriority')"
          :aria-pressed="task.priority"
          @click="emit('togglePriority')"
        >
          !
        </button>
        <button
          type="button"
          :aria-label="t('common.edit')"
          :title="t('common.editWithDeadline')"
          @click="emit('edit')"
        >
          ✎
        </button>
        <button type="button" :aria-label="t('common.delete')" @click="emit('remove')">✕</button>
      </div>
    </div>
  </article>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.task {
  background: var(--input-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-column;
  padding: 11px $space-12;
  display: flex;
  flex-direction: column;
  gap: $space-8;

  &:hover {
    border-color: var(--color-border-stronger);
  }
}

.task--dated {
  border-color: var(--color-danger-border);
}

.task--priority {
  border-left: $border-width-accent solid var(--color-warning);
}

.task__row {
  display: flex;
  gap: $space-10;
  align-items: flex-start;

  input[type='checkbox'] {
    margin-top: $space-2;
  }
}

.task__text {
  flex: 1;
  font-size: $font-size-14;
  word-break: break-word;
  cursor: text;

  .task--done & {
    color: var(--color-text-muted);
    text-decoration: line-through;
  }
}

.task__edit {
  flex: 1;
  padding: $space-4 $space-8;
  font-size: $font-size-14;
}

.task__foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: $space-6;
  min-height: 22px;
}

.task__tags {
  display: flex;
  flex-wrap: wrap;
  gap: $space-4 + 1;
}

.task__tag {
  margin: 0;
}

.task__buttons {
  display: flex;
  gap: $space-4;
  opacity: 0;
  transition: opacity $duration-base;

  .task:hover &,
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
  .task__buttons {
    opacity: 1;

    button {
      min-width: $touch-target-size - 8px;
      min-height: $touch-target-size - 8px;
      font-size: $font-size-13;
    }
  }
}

.task__priority {
  font-weight: $font-weight-heavy;
}

.task__priority--on {
  background: var(--color-warning-subtle);
  color: var(--color-warning);
  border-color: transparent;
}
</style>
