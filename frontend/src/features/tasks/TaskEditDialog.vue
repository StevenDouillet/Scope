<script setup lang="ts">
import { nextTick, onMounted, ref, useTemplateRef } from 'vue';
import WorkItemEditDialog from '@/features/workitems/WorkItemEditDialog.vue';
import { t } from '@/i18n';
import type { Task, TaskChanges, TaskStatus } from '@/services/api/tasksApi';
import { TASK_STATUSES, TASK_TITLE_MAX_LENGTH } from './taskStatuses';

const props = defineProps<{
  task: Task;
}>();

const emit = defineEmits<{
  save: [changes: TaskChanges];
  close: [];
}>();

// Brouillon rempli à l'ouverture ; rien n'est enregistré avant « Enregistrer ».
const title = ref(props.task.title);
const status = ref<TaskStatus>(props.task.status);
const deadline = ref(props.task.deadline ?? '');
const priority = ref(props.task.priority);
const titleInput = useTemplateRef<HTMLInputElement>('titleInput');

onMounted(async () => {
  await nextTick();
  titleInput.value?.focus();
  titleInput.value?.select();
});

function save(): void {
  if (!title.value.trim()) return;
  emit('save', {
    title: title.value.trim(),
    status: status.value,
    priority: priority.value,
    deadline: deadline.value || null,
  });
}
</script>

<template>
  <WorkItemEditDialog
    v-model:status="status"
    v-model:deadline="deadline"
    :title="t('tasks.editTitle')"
    :statuses="TASK_STATUSES"
    @save="save"
    @close="emit('close')"
  >
    <template #fields>
      <label>
        <span>{{ t('common.title') }}</span>
        <input ref="titleInput" v-model="title" required :maxlength="TASK_TITLE_MAX_LENGTH" />
      </label>
    </template>
    <template #extra>
      <label class="check-row">
        <input v-model="priority" type="checkbox" />
        <span>{{ t('tasks.priority') }}</span>
      </label>
    </template>
  </WorkItemEditDialog>
</template>
