<script setup lang="ts">
import { useFreshData } from '@/composables/useFreshData';
import { computed, ref } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import KanbanBoard from '@/components/ui/KanbanBoard.vue';
import PageSkeleton from '@/components/ui/PageSkeleton.vue';
import TagBar from '@/features/workitems/TagBar.vue';
import { filterByTag } from '@/features/workitems/tags';
import type { Task, TaskChanges, TaskStatus } from '@/services/api/tasksApi';
import { t } from '@/i18n';
import { useToastStore } from '@/stores/toast';
import TaskCard from './TaskCard.vue';
import TaskEditDialog from './TaskEditDialog.vue';
import TaskForm from './TaskForm.vue';
import { TASK_COLUMNS } from './taskStatuses';
import { useTasks } from './useTasks';

const {
  tasks,
  tags,
  loaded,
  loadError,
  openCount,
  load,
  add,
  change,
  setStatus,
  toggleDone,
  togglePriority,
  rename,
  remove,
} = useTasks();
const toast = useToastStore();

/** Filtre d'étiquette propre à la page : il ne suit pas d'une page à l'autre. */
const activeTag = ref<string | null>(null);
const visible = computed(() => filterByTag(tasks.value, activeTag.value));

const editingId = ref<string | null>(null);
const editingTask = computed(() => tasks.value.find((task) => task.id === editingId.value));

const description = computed(() => t('tasks.page.description', { count: openCount.value }));

const statusOf = (task: Task): TaskStatus => task.status;

function toggleTag(key: string): void {
  activeTag.value = activeTag.value === key ? null : key;
}

async function saveEdit(id: string, changes: TaskChanges): Promise<void> {
  editingId.value = null;
  if (await change(id, changes)) toast.notify(t('common.saved'));
}

useFreshData(load);
</script>

<template>
  <PageHeader
    :title="t('nav.tasks')"
    :description="loaded && !loadError ? description : undefined"
  />

  <div v-if="loadError" class="box empty" role="alert">
    {{ t('tasks.page.loadError') }}
  </div>
  <template v-else-if="loaded">
    <TagBar v-model="activeTag" :tags="tags" />
    <div class="tasks-page__form"><TaskForm @add="add" /></div>
    <KanbanBoard
      :columns="TASK_COLUMNS"
      :items="visible"
      :status-of="statusOf"
      move-picker
      @move="setStatus"
    >
      <template #card="{ item }">
        <TaskCard
          :task="item"
          :active-tag="activeTag"
          @toggle-done="toggleDone(item.id)"
          @toggle-priority="togglePriority(item.id)"
          @rename="rename(item.id, $event)"
          @edit="editingId = item.id"
          @remove="remove(item.id)"
          @toggle-tag="toggleTag"
        />
      </template>
    </KanbanBoard>
  </template>
  <PageSkeleton v-else variant="board" :columns="TASK_COLUMNS.length" />

  <TaskEditDialog
    v-if="editingTask"
    :key="editingTask.id"
    :task="editingTask"
    @save="saveEdit(editingTask.id, $event)"
    @close="editingId = null"
  />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

// Espace entre la saisie et le kanban (la marge du formulaire s'y fond).
.tasks-page__form {
  margin-bottom: $space-10;
}
</style>
