<script setup lang="ts">
import { nextTick, onMounted, ref, useTemplateRef } from 'vue';
import WorkItemEditDialog from '@/features/workitems/WorkItemEditDialog.vue';
import type {
  JobApplication,
  JobApplicationChanges,
  JobApplicationStatus,
} from '@/services/api/jobApplicationsApi';
import { t } from '@/i18n';
import { normalizeUrl } from '@/utils/url';
import { COMPANY_MAX_LENGTH, JOB_STATUSES, NOTES_MAX_LENGTH, ROLE_MAX_LENGTH } from './jobStatuses';

const props = defineProps<{
  job: JobApplication;
}>();

const emit = defineEmits<{
  save: [changes: JobApplicationChanges];
  close: [];
}>();

// Brouillon rempli à l'ouverture ; rien n'est enregistré avant « Enregistrer ».
const company = ref(props.job.company);
const role = ref(props.job.role);
const url = ref(props.job.url);
const notes = ref(props.job.notes);
const status = ref<JobApplicationStatus>(props.job.status);
const deadline = ref(props.job.deadline ?? '');
const companyInput = useTemplateRef<HTMLInputElement>('companyInput');

onMounted(async () => {
  await nextTick();
  companyInput.value?.focus();
  companyInput.value?.select();
});

function save(): void {
  if (!company.value.trim()) return;
  emit('save', {
    company: company.value.trim(),
    role: role.value.trim(),
    url: url.value.trim() ? normalizeUrl(url.value) : '',
    notes: notes.value,
    status: status.value,
    deadline: deadline.value || null,
  });
}
</script>

<template>
  <WorkItemEditDialog
    v-model:status="status"
    v-model:deadline="deadline"
    :title="t('jobs.editTitle')"
    :statuses="JOB_STATUSES"
    @save="save"
    @close="emit('close')"
  >
    <template #fields>
      <label>
        <span>{{ t('jobs.company') }}</span>
        <input ref="companyInput" v-model="company" required :maxlength="COMPANY_MAX_LENGTH" />
      </label>
      <label>
        <span>{{ t('jobs.role') }}</span><input v-model="role" :maxlength="ROLE_MAX_LENGTH" />
      </label>
      <label>
        <span>{{ t('jobs.offerLink') }}</span><input v-model="url" placeholder="https://…" />
      </label>
    </template>
    <template #extra>
      <label>
        <span>{{ t('jobs.notes') }}</span>
        <textarea
          v-model="notes"
          rows="4"
          :maxlength="NOTES_MAX_LENGTH"
          :placeholder="t('jobs.notesPlaceholder')"
        ></textarea>
      </label>
    </template>
  </WorkItemEditDialog>
</template>
