<script setup lang="ts">
import { nextTick, onMounted, ref, useTemplateRef } from 'vue';
import WorkItemEditDialog from '@/features/workitems/WorkItemEditDialog.vue';
import { t } from '@/i18n';
import type { Project, ProjectStatus } from '@/services/api/projectsApi';
import type { ProjectChanges } from './useProjects';
import { PROJECT_STATUSES, PROJECT_TITLE_MAX_LENGTH } from './projectStatuses';

const props = defineProps<{
  project: Project;
}>();

const emit = defineEmits<{
  save: [changes: ProjectChanges];
  close: [];
}>();

// Brouillon rempli à l'ouverture ; rien n'est enregistré avant « Enregistrer ».
const title = ref(props.project.title);
const status = ref<ProjectStatus>(props.project.status);
const deadline = ref(props.project.deadline ?? '');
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
    deadline: deadline.value || null,
  });
}
</script>

<template>
  <WorkItemEditDialog
    v-model:status="status"
    v-model:deadline="deadline"
    :title="t('projects.editTitle')"
    :statuses="PROJECT_STATUSES"
    @save="save"
    @close="emit('close')"
  >
    <template #fields>
      <label>
        <span>{{ t('common.title') }}</span>
        <input ref="titleInput" v-model="title" required :maxlength="PROJECT_TITLE_MAX_LENGTH" />
      </label>
    </template>
  </WorkItemEditDialog>
</template>
