<script setup lang="ts">
import { onMounted, ref, useTemplateRef } from 'vue';
import type { JobApplicationStatus, NewJobApplication } from '@/services/api/jobApplicationsApi';
import { COMPANY_MAX_LENGTH, JOB_STATUSES, ROLE_MAX_LENGTH } from './jobStatuses';

const emit = defineEmits<{
  add: [input: NewJobApplication];
  cancel: [];
}>();

const company = ref('');
const role = ref('');
const url = ref('');
const status = ref<JobApplicationStatus>('APPLIED');
const companyInput = useTemplateRef<HTMLInputElement>('companyInput');

onMounted(() => companyInput.value?.focus());

function submit(): void {
  if (!company.value.trim()) return;
  emit('add', { company: company.value, role: role.value, url: url.value, status: status.value });
  company.value = '';
  role.value = '';
  url.value = '';
}
</script>

<template>
  <form class="job-form" autocomplete="off" @submit.prevent="submit">
    <input
      ref="companyInput"
      v-model="company"
      placeholder="Entreprise"
      aria-label="Entreprise"
      required
      :maxlength="COMPANY_MAX_LENGTH"
    />
    <input v-model="role" placeholder="Poste" aria-label="Poste" :maxlength="ROLE_MAX_LENGTH" />
    <input v-model="url" placeholder="Lien de l'offre (facultatif)" aria-label="Lien de l'offre" />
    <select v-model="status" aria-label="Étape">
      <option v-for="option in JOB_STATUSES" :key="option.value" :value="option.value">
        {{ option.label }}
      </option>
    </select>
    <button type="submit" class="primary">Ajouter</button>
    <button type="button" @click="emit('cancel')">Annuler</button>
  </form>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.job-form {
  display: flex;
  gap: $space-10;
  flex-wrap: wrap;
  margin-bottom: $space-18;

  input {
    flex: 1 1 170px;
  }

  select {
    width: auto;
  }
}
</style>
