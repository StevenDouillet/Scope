<script setup lang="ts">
import { nextTick, onMounted, ref, useTemplateRef } from 'vue';
import WorkItemEditDialog from '@/features/workitems/WorkItemEditDialog.vue';
import { t } from '@/i18n';
import type { Project, ProjectStatus } from '@/services/api/projectsApi';
import type { ProjectChanges } from './useProjects';
import ProjectLogo from './ProjectLogo.vue';
import { readLogo } from './logoImage';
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
const logo = ref(props.project.logo);
const logoError = ref(false);
const titleInput = useTemplateRef<HTMLInputElement>('titleInput');

onMounted(async () => {
  await nextTick();
  titleInput.value?.focus();
  titleInput.value?.select();
});

async function onLogoChosen(event: Event): Promise<void> {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  if (!file) return;
  try {
    logo.value = await readLogo(file);
    logoError.value = false;
  } catch {
    logoError.value = true;
  }
  // Permet de rechoisir le même fichier.
  input.value = '';
}

function save(): void {
  if (!title.value.trim()) return;
  emit('save', {
    title: title.value.trim(),
    status: status.value,
    deadline: deadline.value || null,
    logo: logo.value,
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
    <template #extra>
      <div class="logo-field">
        <ProjectLogo :project="{ id: project.id, title, logo }" />
        <label class="logo-field__choose">
          {{ logo ? t('projects.logo.change') : t('projects.logo.choose') }}
          <input type="file" accept="image/*" class="logo-field__input" @change="onLogoChosen" />
        </label>
        <button v-if="logo" type="button" @click="logo = null">
          {{ t('projects.logo.remove') }}
        </button>
      </div>
      <p v-if="logoError" class="logo-field__error" role="alert">{{ t('projects.logo.error') }}</p>
    </template>
  </WorkItemEditDialog>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.logo-field {
  display: flex;
  align-items: center;
  gap: $space-10;
}

// Présenté comme un bouton ; le champ natif reste accessible au clavier.
.logo-field .logo-field__choose {
  position: relative;
  display: block;
  padding: $space-8 $space-14;
  border: $border-width solid var(--color-border-strong);
  border-radius: $radius-sm;
  font-size: $font-size-13;
  cursor: pointer;

  &:hover {
    border-color: var(--color-primary);
  }

  &:focus-within {
    outline: 2px solid var(--color-primary);
    outline-offset: 2px;
  }
}

.logo-field__input {
  position: absolute;
  inset: 0;
  opacity: 0;
  cursor: pointer;
}

.logo-field__error {
  margin: 0;
  font-size: $font-size-12;
  color: var(--color-danger);
}
</style>
