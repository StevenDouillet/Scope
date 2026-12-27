<script setup lang="ts">
import { t } from '@/i18n';
import type { Project } from '@/services/api/projectsApi';
import ProjectLogo from './ProjectLogo.vue';
import { openStepCount } from './projectSteps';

/**
 * Accès rapide aux projets livrés, présentés comme des icônes d'application.
 */
defineProps<{ projects: readonly Project[] }>();
</script>

<template>
  <nav v-if="projects.length" class="delivered" :aria-label="t('projects.column.done')">
    <RouterLink
      v-for="project in projects"
      :key="project.id"
      :to="{ name: 'project', params: { id: project.id } }"
      class="delivered__item"
      :title="project.title"
    >
      <ProjectLogo :project="project" class="delivered__logo" />
      <span class="delivered__name">{{ project.title }}</span>
      <span
        v-if="openStepCount(project.subtasks)"
        class="delivered__count tabular"
        :title="t('projects.board.todoCount', { count: openStepCount(project.subtasks) })"
        >{{ openStepCount(project.subtasks) }}</span
      >
    </RouterLink>
  </nav>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

$item-width: 88px;

.delivered {
  display: flex;
  flex-wrap: wrap;
  gap: $space-14;
  margin-bottom: $space-24;

  // Mobile : une seule ligne, à faire défiler.
  @include below($breakpoint-mobile) {
    flex-wrap: nowrap;
    gap: $space-8;
    // Débord interne : la pastille et le survol ne sont pas rognés.
    padding-top: $space-6;
    overflow-x: auto;
    scrollbar-width: none;
  }
}

.delivered__item {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: $space-8;
  width: $item-width;
  flex-shrink: 0;
  color: var(--color-text-secondary);
  text-decoration: none;

  &:hover {
    color: var(--color-text-primary);
  }

  &:focus-visible {
    outline: 2px solid var(--color-primary);
    outline-offset: 4px;
    border-radius: $radius-sm;
  }
}

.delivered__logo {
  transition:
    transform $duration-base,
    border-color $duration-base;

  .delivered__item:hover & {
    transform: translateY(-2px);
    border-color: var(--color-primary);
  }
}

.delivered__name {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: $font-size-12;
}

// Cartes restantes, en pastille au coin du logo.
.delivered__count {
  position: absolute;
  top: -5px;
  right: calc(50% - #{$project-logo-size * 0.5} - 6px);
  min-width: 18px;
  padding: 0 $space-4;
  border-radius: $radius-md;
  background: var(--color-primary);
  color: var(--color-primary-ink);
  font-size: $font-size-11;
  font-weight: $font-weight-bold;
  line-height: 18px;
  text-align: center;
}
</style>
