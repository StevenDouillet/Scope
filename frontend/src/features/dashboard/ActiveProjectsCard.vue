<script setup lang="ts">
import AppCard from '@/components/ui/AppCard.vue';
import type { Project } from '@/services/api/projectsApi';

defineProps<{
  projects: readonly Project[];
  ideaCount: number;
}>();

const nextStep = (project: Project) => project.subtasks.find((subtask) => !subtask.done);
</script>

<template>
  <AppCard title="Projets en cours" :subtitle="`${ideaCount} idées en réserve`">
    <template #actions>
      <button type="button" @click="$router.push({ name: 'projects' })">Tous les projets →</button>
    </template>

    <div v-for="project in projects" :key="project.id" class="project-row">
      <div class="project-row__head">
        <b>{{ project.title }}</b>
        <small v-if="project.progress.total" class="tabular"
          >{{ project.progress.done }}/{{ project.progress.total }}</small
        >
      </div>
      <template v-if="project.progress.total">
        <div class="bar project-row__bar">
          <i :style="{ width: `${project.progress.percent}%` }"></i>
        </div>
        <small v-if="nextStep(project)">Suivant : {{ nextStep(project)?.title }}</small>
      </template>
    </div>
    <p v-if="!projects.length" class="empty">
      Aucun projet en cours. Passe une idée en « En cours » depuis la page Projets.
    </p>
  </AppCard>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.project-row {
  padding: $space-11 0;
  border-bottom: $border-width solid var(--color-border);

  &:last-child {
    border-bottom: 0;
  }
}

.project-row__head {
  display: flex;
  justify-content: space-between;
  gap: $space-10;

  b {
    font-weight: $font-weight-semibold;
  }
}

.project-row__bar {
  margin: $space-8 0 $space-6;
}
</style>
