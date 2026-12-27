<script setup lang="ts">
import { tagHue } from '@/features/workitems/tags';
import type { Project } from '@/services/api/projectsApi';
import { projectInitials } from './projectStatuses';

/** Logo d'un projet, ou ses initiales sur une couleur stable qui lui est propre. */
defineProps<{ project: Pick<Project, 'id' | 'title' | 'logo'> }>();
</script>

<template>
  <span
    class="logo"
    :class="{ 'logo--image': project.logo }"
    :style="{ '--hue': tagHue(project.id) }"
    aria-hidden="true"
  >
    <img v-if="project.logo" :src="project.logo" alt="" />
    <template v-else>{{ projectInitials(project.title) }}</template>
  </span>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

// Couleurs dérivées de la teinte du projet, comme les étiquettes.
.logo {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: $project-logo-size;
  height: $project-logo-size;
  border-radius: $radius-xl;
  border: $border-width solid hsl(var(--hue) 60% 45%);
  background: linear-gradient(145deg, hsl(var(--hue) 55% 42%), hsl(var(--hue) 55% 20%));
  color: hsl(var(--hue) 90% 93%);
  font-size: $font-size-17;
  font-weight: $font-weight-heavy;
}

// Vrai logo : fond neutre, pour laisser vivre ses propres couleurs.
.logo--image {
  background: var(--card-background);
  border-color: var(--color-border-strong);

  img {
    width: 40px;
    height: 40px;
    object-fit: contain;
  }
}
</style>
