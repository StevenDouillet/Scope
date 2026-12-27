<script setup lang="ts">
import { useFreshData } from '@/composables/useFreshData';
import { storeToRefs } from 'pinia';
import { computed, ref, watch } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import KanbanBoard from '@/components/ui/KanbanBoard.vue';
import PageSkeleton from '@/components/ui/PageSkeleton.vue';
import TagBar from '@/features/workitems/TagBar.vue';
import { filterByTag } from '@/features/workitems/tags';
import type { Task, TaskChanges, TaskStatus } from '@/services/api/tasksApi';
import { t } from '@/i18n';
import { useLayoutStore } from '@/stores/layout';
import { useToastStore } from '@/stores/toast';
import TaskCard from './TaskCard.vue';
import TaskEditDialog from './TaskEditDialog.vue';
import { TASK_COLUMNS, TASK_TITLE_MAX_LENGTH } from './taskStatuses';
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
  move,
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

// Raccourci `T` : ouvre la saisie de la colonne « À faire ».
const creating = ref<TaskStatus | null>(null);
const { taskInputFocusPending } = storeToRefs(useLayoutStore());
watch(
  taskInputFocusPending,
  (pending) => {
    if (!pending) return;
    creating.value = 'TODO';
    taskInputFocusPending.value = false;
  },
  { immediate: true },
);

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
    <KanbanBoard
      v-model:creating="creating"
      :columns="TASK_COLUMNS"
      :items="visible"
      :status-of="statusOf"
      move-picker
      :create-label="t('tasks.new')"
      :create-max-length="TASK_TITLE_MAX_LENGTH"
      @move="move"
      @create="(status, title) => add(title, false, status)"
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
