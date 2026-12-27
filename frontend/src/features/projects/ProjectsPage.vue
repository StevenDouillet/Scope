<script setup lang="ts">
import { useFreshData } from '@/composables/useFreshData';
import { computed, ref } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import KanbanBoard from '@/components/ui/KanbanBoard.vue';
import PageSkeleton from '@/components/ui/PageSkeleton.vue';
import TagBar from '@/features/workitems/TagBar.vue';
import { filterByTag } from '@/features/workitems/tags';
import type { Project, ProjectStatus } from '@/services/api/projectsApi';
import { t, tn } from '@/i18n';
import { useToastStore } from '@/stores/toast';
import DeliveredStrip from './DeliveredStrip.vue';
import ProjectCard from './ProjectCard.vue';
import ProjectEditDialog from './ProjectEditDialog.vue';
import { PROJECT_COLUMNS, PROJECT_TITLE_MAX_LENGTH } from './projectStatuses';
import { useProjects, type ProjectChanges } from './useProjects';

const {
  projects,
  tags,
  loaded,
  loadError,
  activeCount,
  ideaCount,
  deliveredCount,
  load,
  add,
  change,
  setStatus,
  rename,
  remove,
  addSubtask,
  toggleSubtask,
  renameSubtask,
  removeSubtask,
} = useProjects();
const toast = useToastStore();

/** Filtre d'étiquette propre à la page : il ne suit pas d'une page à l'autre. */
const activeTag = ref<string | null>(null);
const visible = computed(() => filterByTag(projects.value, activeTag.value));
const delivered = computed(() => visible.value.filter((project) => project.status === 'DONE'));

const newTitle = ref('');
const editingId = ref<string | null>(null);
const editingProject = computed(() => projects.value.find((p) => p.id === editingId.value));

const description = computed(() =>
  t('projects.page.description', {
    active: activeCount.value,
    ideas: tn('projects.page.ideaCount', ideaCount.value),
    delivered: tn('projects.page.deliveredCount', deliveredCount.value),
  }),
);

const statusOf = (project: Project): ProjectStatus => project.status;

function toggleTag(key: string): void {
  activeTag.value = activeTag.value === key ? null : key;
}

function submit(): void {
  void add(newTitle.value);
  newTitle.value = '';
}

async function saveEdit(id: string, changes: ProjectChanges): Promise<void> {
  editingId.value = null;
  if (await change(id, changes)) toast.notify(t('common.saved'));
}

useFreshData(load);
</script>

<template>
  <PageHeader
    :title="t('nav.projects')"
    :description="loaded && !loadError ? description : undefined"
  />

  <div v-if="loadError" class="box empty" role="alert">
    {{ t('projects.page.loadError') }}
  </div>
  <template v-else-if="loaded">
    <DeliveredStrip :projects="delivered" />
    <TagBar v-model="activeTag" :tags="tags" />
    <form class="projects-page__form" autocomplete="off" @submit.prevent="submit">
      <input
        v-model="newTitle"
        :placeholder="t('projects.newPlaceholder')"
        :aria-label="t('projects.new')"
        :maxlength="PROJECT_TITLE_MAX_LENGTH"
      />
      <button type="submit" class="primary">{{ t('common.add') }}</button>
    </form>
    <KanbanBoard
      :columns="PROJECT_COLUMNS"
      :items="visible"
      :status-of="statusOf"
      @move="setStatus"
    >
      <template #card="{ item }">
        <ProjectCard
          :project="item"
          :active-tag="activeTag"
          @set-status="setStatus(item.id, $event)"
          @rename="rename(item.id, $event)"
          @edit="editingId = item.id"
          @remove="remove(item.id)"
          @add-subtask="addSubtask(item.id, $event)"
          @toggle-subtask="toggleSubtask(item.id, $event)"
          @rename-subtask="(subtaskId, title) => renameSubtask(item.id, subtaskId, title)"
          @remove-subtask="removeSubtask(item.id, $event)"
          @toggle-tag="toggleTag"
        />
      </template>
    </KanbanBoard>
  </template>
  <PageSkeleton v-else variant="board" :columns="PROJECT_COLUMNS.length" />

  <ProjectEditDialog
    v-if="editingProject"
    :key="editingProject.id"
    :project="editingProject"
    @save="saveEdit(editingProject.id, $event)"
    @close="editingId = null"
  />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.projects-page__form {
  display: flex;
  gap: $space-10;
  margin-bottom: $space-18;

  input {
    flex: 1;
    min-width: 0;
  }
}
</style>
