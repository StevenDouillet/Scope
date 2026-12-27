<script setup lang="ts">
import { onMounted, ref, useTemplateRef } from 'vue';
import type { NewJobApplication } from '@/services/api/jobApplicationsApi';
import { t } from '@/i18n';
import { COMPANY_MAX_LENGTH, ROLE_MAX_LENGTH } from './jobStatuses';

/** Saisie d'une candidature en tête d'une colonne ; l'étape est celle de la colonne. */
const emit = defineEmits<{
  add: [input: Omit<NewJobApplication, 'status'>];
  cancel: [];
}>();

const company = ref('');
const role = ref('');
const url = ref('');
const companyInput = useTemplateRef<HTMLInputElement>('companyInput');

onMounted(() => companyInput.value?.focus());

function submit(): void {
  if (!company.value.trim()) return;
  emit('add', { company: company.value, role: role.value, url: url.value });
  company.value = '';
  role.value = '';
  url.value = '';
}
</script>

<template>
  <form class="job-form" autocomplete="off" @submit.prevent="submit" @keydown.esc="emit('cancel')">
    <input
      ref="companyInput"
      v-model="company"
      :placeholder="t('jobs.company')"
      :aria-label="t('jobs.company')"
      required
      :maxlength="COMPANY_MAX_LENGTH"
    />
    <input
      v-model="role"
      :placeholder="t('jobs.role')"
      :aria-label="t('jobs.role')"
      :maxlength="ROLE_MAX_LENGTH"
    />
    <input
      v-model="url"
      :placeholder="t('jobs.offerLinkOptional')"
      :aria-label="t('jobs.offerLink')"
    />
    <div class="job-form__actions">
      <button type="button" @click="emit('cancel')">{{ t('common.cancel') }}</button>
      <button type="submit" class="primary">{{ t('common.add') }}</button>
    </div>
  </form>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.job-form {
  display: flex;
  flex-direction: column;
  gap: $space-8;

  input {
    padding: $space-8 $space-10;
    font-size: $font-size-13;
  }
}

.job-form__actions {
  display: flex;
  justify-content: flex-end;
  gap: $space-8;

  button {
    padding: $space-6 $space-10;
    font-size: $font-size-12;
  }
}
</style>
