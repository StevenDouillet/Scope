<script setup lang="ts">
import { computed, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import PageHeader from '@/components/layout/PageHeader.vue';
import KanbanBoard from '@/components/ui/KanbanBoard.vue';
import PageSkeleton from '@/components/ui/PageSkeleton.vue';
import { useFreshData } from '@/composables/useFreshData';
import { t } from '@/i18n';
import type { ProjectStatus, Subtask, SubtaskStatus } from '@/services/api/projectsApi';
import { useToastStore } from '@/stores/toast';
import ProjectEditDialog from './ProjectEditDialog.vue';
import ProjectStepCard from './ProjectStepCard.vue';
import { STEP_COLUMNS } from './projectSteps';
import { PROJECT_STATUSES, SUBTASK_TITLE_MAX_LENGTH } from './projectStatuses';
import { useProjects, type ProjectChanges } from './useProjects';

/** Page d'un projet : son kanban, dont les cartes sont les étapes du projet. */

const {
  projects,
  loaded,
  loadError,
  load,
  change,
  remove,
  setStatus,
  addSubtask,
  setSubtaskStatus,
  toggleSubtask,
  renameSubtask,
  removeSubtask,
} = useProjects();

const route = useRoute();
const router = useRouter();
const toast = useToastStore();
const editing = ref(false);
const project = computed(() => projects.value.find((p) => p.id === route.params.id));

const newStep = ref('');

function submit(): void {
  if (!project.value) return;
  void addSubtask(project.value.id, newStep.value);
  newStep.value = '';
}

const stepStatus = (step: Subtask): SubtaskStatus => step.status;

function moveStep(stepId: string, status: SubtaskStatus): void {
  if (project.value) void setSubtaskStatus(project.value.id, stepId, status);
}

function onStatusChange(event: Event): void {
  if (!project.value || !(event.target instanceof HTMLSelectElement)) return;
  void setStatus(project.value.id, event.target.value as ProjectStatus);
}

async function saveEdit(changes: ProjectChanges): Promise<void> {
  editing.value = false;
  if (project.value && (await change(project.value.id, changes))) toast.notify(t('common.saved'));
}

async function removeProject(): Promise<void> {
  if (!project.value) return;
  const { id, title } = project.value;
  if (!window.confirm(t('projects.confirmDelete', { title }))) return;
  await remove(id);
  await router.push({ name: 'projects' });
}

useFreshData(load);
</script>

<template>
  <RouterLink :to="{ name: 'projects' }" class="project-page__back">
    ← {{ t('nav.projects') }}
  </RouterLink>

  <div v-if="loadError" class="box empty" role="alert">{{ t('projects.page.loadError') }}</div>
  <template v-else-if="project">
    <PageHeader :title="project.title">
      <template #actions>
        <div class="project-page__actions">
          <select
            :value="project.status"
            :aria-label="t('projects.statusLabel')"
            @change="onStatusChange"
          >
            <option v-for="status in PROJECT_STATUSES" :key="status.value" :value="status.value">
              {{ status.label }}
            </option>
          </select>
          <button
            type="button"
            :aria-label="t('projects.editTitle')"
            :title="t('common.editWithDeadline')"
            @click="editing = true"
          >
            ✎
          </button>
          <button type="button" :aria-label="t('projects.delete')" @click="removeProject">✕</button>
        </div>
      </template>
    </PageHeader>
    <form class="project-page__form" autocomplete="off" @submit.prevent="submit">
      <input
        v-model="newStep"
        :placeholder="t('projects.board.newPlaceholder')"
        :aria-label="t('projects.board.new')"
        :maxlength="SUBTASK_TITLE_MAX_LENGTH"
      />
      <button type="submit" class="primary">{{ t('common.add') }}</button>
    </form>
    <KanbanBoard
      :columns="STEP_COLUMNS"
      :items="project.subtasks"
      :status-of="stepStatus"
      move-picker
      @move="moveStep"
    >
      <template #card="{ item }">
        <ProjectStepCard
          :step="item"
          @toggle-done="toggleSubtask(project.id, item.id)"
          @rename="renameSubtask(project.id, item.id, $event)"
          @remove="removeSubtask(project.id, item.id)"
        />
      </template>
    </KanbanBoard>
    <ProjectEditDialog
      v-if="editing"
      :project="project"
      @save="saveEdit"
      @close="editing = false"
    />
  </template>
  <div v-else-if="loaded" class="box empty">{{ t('projects.board.notFound') }}</div>
  <PageSkeleton v-else variant="board" :columns="STEP_COLUMNS.length" />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.project-page__back {
  display: inline-block;
  margin-bottom: $space-12;
  font-size: $font-size-13;
  color: var(--color-text-muted);
  text-decoration: none;

  &:hover {
    color: var(--color-primary-light);
  }
}

.project-page__actions {
  display: flex;
  gap: $space-8;
}

.project-page__form {
  display: flex;
  gap: $space-10;
  margin-bottom: $space-18;

  input {
    flex: 1;
    min-width: 0;
  }
}
</style>
