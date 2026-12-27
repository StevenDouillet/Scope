<script setup lang="ts">
import { computed } from 'vue';
import { t } from '@/i18n';
import type { Project } from '@/services/api/projectsApi';
import ProjectLogo from './ProjectLogo.vue';
import { openStepCount } from './projectSteps';

/**
 * Accès rapide aux projets livrés : une tuile par projet, avec son logo.
 * Partagé par la page Projets et la vue d'ensemble ; rien ne s'affiche sans projet livré.
 */
const props = defineProps<{
  /** Projets de la page, tous statuts confondus. */
  projects: readonly Project[];
}>();

const delivered = computed(() =>
  props.projects
    .filter((project) => project.status === 'DONE')
    .map((project) => ({ project, todo: openStepCount(project.subtasks) })),
);
</script>

<template>
  <nav v-if="delivered.length" class="delivered" :aria-label="t('projects.column.done')">
    <RouterLink
      v-for="{ project, todo } in delivered"
      :key="project.id"
      :to="{ name: 'project', params: { id: project.id } }"
      class="delivered__item"
      :title="project.title"
    >
      <ProjectLogo :project="project" class="delivered__logo" />
      <span class="delivered__text">
        <span class="delivered__name">{{ project.title }}</span>
        <span class="delivered__state" :class="{ 'delivered__state--todo': todo }">{{
          todo ? t('projects.board.todoCount', { count: todo }) : t('projects.status.done')
        }}</span>
      </span>
    </RouterLink>
  </nav>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.delivered {
  display: flex;
  flex-wrap: wrap;
  gap: $space-10;
  margin-bottom: $space-18;

  // Mobile : une seule ligne, à faire défiler.
  @include below($breakpoint-mobile) {
    flex-wrap: nowrap;
    gap: $space-8;
    overflow-x: auto;
    scrollbar-width: none;
  }
}

.delivered__item {
  display: flex;
  align-items: center;
  gap: $space-10;
  flex-shrink: 0;
  width: $delivered-tile-width;
  padding: $space-8 $space-10;
  background: var(--card-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  color: var(--color-text-primary);
  text-decoration: none;
  transition: border-color $duration-base;

  &:hover {
    border-color: var(--color-primary);
  }

  &:focus-visible {
    outline: 2px solid var(--color-primary);
    outline-offset: -2px;
  }

  .delivered__logo {
    width: $project-logo-size-small;
    height: $project-logo-size-small;
    border-radius: $radius-md;
    font-size: $font-size-13;
  }
}

.delivered__text {
  display: flex;
  flex-direction: column;
  gap: $space-2;
  min-width: 0;
}

.delivered__name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: $font-size-14;
  font-weight: $font-weight-semibold;
}

.delivered__state {
  font-size: $font-size-12;
  color: var(--color-text-muted);
}

.delivered__state--todo {
  color: var(--color-primary-light);
}
</style>
