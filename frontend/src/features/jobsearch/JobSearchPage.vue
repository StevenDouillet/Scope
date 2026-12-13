<script setup lang="ts">
import { useFreshData } from '@/composables/useFreshData';
import { computed, ref } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import KanbanBoard from '@/components/ui/KanbanBoard.vue';
import PageSkeleton from '@/components/ui/PageSkeleton.vue';
import type {
  JobApplication,
  JobApplicationChanges,
  JobApplicationStatus,
  NewJobApplication,
} from '@/services/api/jobApplicationsApi';
import { t } from '@/i18n';
import { useToastStore } from '@/stores/toast';
import JobCard from './JobCard.vue';
import JobEditDialog from './JobEditDialog.vue';
import JobForm from './JobForm.vue';
import JobStats from './JobStats.vue';
import { JOB_COLUMNS } from './jobStatuses';
import { useJobApplications } from './useJobApplications';

const { jobs, loaded, loadError, stats, load, add, change, setStatus, recordFollowUp, remove } =
  useJobApplications();
const toast = useToastStore();

const formOpen = ref(false);
const editingId = ref<string | null>(null);
const editingJob = computed(() => jobs.value.find((job) => job.id === editingId.value));

const statusOf = (job: JobApplication): JobApplicationStatus => job.status;

async function submit(input: NewJobApplication): Promise<void> {
  formOpen.value = false;
  await add(input);
}

async function saveEdit(id: string, changes: JobApplicationChanges): Promise<void> {
  editingId.value = null;
  if (await change(id, changes)) toast.notify(t('common.saved'));
}

useFreshData(load);
</script>

<template>
  <PageHeader :title="t('jobs.page.title')" :description="t('jobs.page.description')">
    <template #actions>
      <button type="button" class="primary" @click="formOpen = true">
        ＋ {{ t('jobs.page.new') }}
      </button>
    </template>
  </PageHeader>

  <div v-if="loadError" class="box empty" role="alert">
    {{ t('jobs.page.loadError') }}
  </div>
  <template v-else-if="loaded">
    <JobStats :stats="stats" />
    <JobForm v-if="formOpen" @add="submit" @cancel="formOpen = false" />
    <KanbanBoard :columns="JOB_COLUMNS" :items="jobs" :status-of="statusOf" @move="setStatus">
      <template #card="{ item }">
        <JobCard
          :job="item"
          @set-status="setStatus(item.id, $event)"
          @edit="change(item.id, $event)"
          @open-editor="editingId = item.id"
          @follow-up="recordFollowUp(item.id)"
          @remove="remove(item.id)"
        />
      </template>
    </KanbanBoard>
  </template>
  <PageSkeleton v-else variant="board" :columns="JOB_COLUMNS.length" stats />

  <JobEditDialog
    v-if="editingJob"
    :key="editingJob.id"
    :job="editingJob"
    @save="saveEdit(editingJob.id, $event)"
    @close="editingId = null"
  />
</template>
