<script setup lang="ts">
import { computed, nextTick, ref, useTemplateRef } from 'vue';
import DeadlineBadge from '@/components/ui/DeadlineBadge.vue';
import { TASK_TITLE_MAX_LENGTH, taskStatusLabel } from '@/features/tasks/taskStatuses';
import TagChip from '@/features/workitems/TagChip.vue';
import { t } from '@/i18n';
import type { Task } from '@/services/api/tasksApi';

const props = defineProps<{
  task: Task;
  activeTag: string | null;
}>();

const emit = defineEmits<{
  toggleDone: [];
  togglePriority: [];
  nextStatus: [];
  rename: [title: string];
  edit: [];
  remove: [];
  toggleTag: [key: string];
}>();

const done = computed(() => props.task.status === 'DONE');
const editing = ref(false);
const draft = ref('');
const input = useTemplateRef<HTMLInputElement>('input');

async function startEdit(): Promise<void> {
  draft.value = props.task.title;
  editing.value = true;
  await nextTick();
  input.value?.focus();
  input.value?.select();
}

function commit(): void {
  if (!editing.value) return;
  editing.value = false;
  emit('rename', draft.value);
}
</script>

<template>
  <li class="line item" :class="{ 'item--done': done }">
    <div class="item__main">
      <input
        type="checkbox"
        :checked="done"
        :aria-label="done ? t('tasks.reopen') : t('tasks.complete')"
        @change="emit('toggleDone')"
      />
      <input
        v-if="editing"
        ref="input"
        v-model="draft"
        class="item__edit"
        :maxlength="TASK_TITLE_MAX_LENGTH"
        @blur="commit"
        @keydown.enter="commit"
        @keydown.escape="editing = false"
      />
      <template v-else>
        <span class="item__title" :title="t('common.doubleClickToEdit')" @dblclick="startEdit">{{
          task.title
        }}</span>
        <TagChip
          v-for="tag in task.tags"
          :key="tag.key"
          :tag="tag"
          :active="tag.key === activeTag"
          @toggle="emit('toggleTag', $event)"
        />
      </template>
    </div>
    <div class="item__side">
      <DeadlineBadge v-if="task.deadline" :deadline="task.deadline" :muted="done" />
      <button
        type="button"
        class="item__priority"
        :class="{ 'item__priority--on': task.priority }"
        :title="task.priority ? t('tasks.removePriority') : t('tasks.markPriority')"
        :aria-pressed="task.priority"
        @click="emit('togglePriority')"
      >
        !
      </button>
      <button
        v-if="!done"
        type="button"
        class="item__status"
        :class="`item__status--${task.status.toLowerCase()}`"
        :title="t('dashboard.changeStatus')"
        @click="emit('nextStatus')"
      >
        {{ taskStatusLabel(task.status) }}
      </button>
      <button
        type="button"
        class="item__reveal"
        :aria-label="t('common.edit')"
        :title="t('common.editWithDeadline')"
        @click="emit('edit')"
      >
        ✎
      </button>
      <button
        type="button"
        class="item__reveal"
        :aria-label="t('common.delete')"
        @click="emit('remove')"
      >
        ✕
      </button>
    </div>
  </li>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.item {
  padding: $space-10 0;
  gap: $space-10;
}

.item__main {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: $space-8 $space-10;
  flex: 1;
  min-width: 0;
}

.item__title {
  word-break: break-word;
  cursor: text;

  .item--done & {
    color: var(--color-text-muted);
    text-decoration: line-through;
  }
}

.item__edit {
  flex: 1;
  padding: 5px $space-8;
}

.item__side {
  display: flex;
  align-items: center;
  gap: $space-6;
  flex-shrink: 0;

  button {
    padding: $space-3 $space-8;
    font-size: $font-size-11;
    border-radius: $radius-xs;
  }
}

.item__status {
  min-width: 76px;
  font-weight: $font-weight-semibold;
  border-color: transparent;

  &:hover {
    border-color: var(--color-primary);
  }

  &--todo {
    background: var(--tag-background);
    color: var(--tag-text-color);
  }

  &--doing {
    background: var(--color-primary-subtle);
    color: var(--color-primary-tag);
  }

  &--waiting {
    background: var(--color-info-subtle);
    color: var(--color-info);
  }
}

// Actions secondaires visibles au survol de la ligne (ou au clavier).
.item__priority {
  font-weight: $font-weight-heavy;
  color: var(--color-text-muted);
  background: none;
  border-color: transparent;
  opacity: 0;

  &--on {
    opacity: 1;
    background: var(--color-warning-subtle);
    color: var(--color-warning);
  }
}

.item__reveal {
  opacity: 0;
}

.item:hover .item__reveal,
.item:hover .item__priority,
.item__reveal:focus-visible,
.item__priority:focus-visible {
  opacity: 1;
}
</style>
