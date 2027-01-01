<script setup lang="ts">
import { storeToRefs } from 'pinia';
import { nextTick, ref, useTemplateRef, watch } from 'vue';
import { t } from '@/i18n';
import { useLayoutStore } from '@/stores/layout';
import { TASK_TITLE_MAX_LENGTH } from './taskStatuses';

const emit = defineEmits<{
  add: [title: string, priority: boolean];
}>();

const title = ref('');
const priority = ref(false);
const input = useTemplateRef<HTMLInputElement>('input');

// Raccourci `T` : le champ prend le focus dès qu'il est affiché.
const layout = useLayoutStore();
const { taskInputFocusPending } = storeToRefs(layout);
watch(
  taskInputFocusPending,
  async (pending) => {
    if (!pending) return;
    await nextTick();
    input.value?.focus();
    taskInputFocusPending.value = false;
  },
  { immediate: true },
);

function submit(): void {
  if (!title.value.trim()) return;
  emit('add', title.value, priority.value);
  title.value = '';
  priority.value = false;
}
</script>

<template>
  <form class="task-form" autocomplete="off" @submit.prevent="submit">
    <input
      ref="input"
      v-model="title"
      :placeholder="t('tasks.newPlaceholder')"
      :aria-label="t('tasks.new')"
      :maxlength="TASK_TITLE_MAX_LENGTH"
    />
    <button
      type="button"
      :class="{ 'task-form__priority--on': priority }"
      :title="t('tasks.priority')"
      :aria-pressed="priority"
      @click="priority = !priority"
    >
      !
    </button>
    <button type="submit" class="primary">{{ t('common.add') }}</button>
  </form>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.task-form {
  display: flex;
  gap: $space-10;
  margin-bottom: $space-8;

  input {
    flex: 1;
    min-width: 0;
  }
}

.task-form__priority--on {
  background: var(--color-warning-subtle);
  border-color: var(--priority-border);
  color: var(--color-warning);
  font-weight: $font-weight-bold;
}
</style>
