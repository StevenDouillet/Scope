<script setup lang="ts">
import { useFreshData } from '@/composables/useFreshData';
import { computed, ref } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import KanbanBoard from '@/components/ui/KanbanBoard.vue';
import type {
  JobApplication,
  JobApplicationChanges,
  JobApplicationStatus,
  NewJobApplication,
} from '@/services/api/jobApplicationsApi';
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
  if (await change(id, changes)) toast.notify('Modifications enregistrées');
}

useFreshData(load);
</script>

<template>
  <PageHeader
    title="Recherche d'emploi"
    description="Glisse une candidature d'étape en étape · relance conseillée après 7 jours sans nouvelles"
  >
    <template #actions>
      <button type="button" class="primary" @click="formOpen = true">
        ＋ Nouvelle candidature
      </button>
    </template>
  </PageHeader>

  <div v-if="loadError" class="box empty" role="alert">
    Impossible de charger les candidatures. Vérifie ta connexion puis recharge la page.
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

  <JobEditDialog
    v-if="editingJob"
    :key="editingJob.id"
    :job="editingJob"
    @save="saveEdit(editingJob.id, $event)"
    @close="editingId = null"
  />
</template>
