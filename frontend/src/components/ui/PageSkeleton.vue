<script setup lang="ts">
import { t } from '@/i18n';
import SkeletonBlock from './SkeletonBlock.vue';

/**
 * Silhouette d'une page pendant son premier chargement, pour que le contenu
 * n'apparaisse pas d'un coup. Elle reprend la mise en page réelle (colonnes de
 * kanban, tuiles, cartes de la vue d'ensemble) et n'apparaît qu'après un court
 * délai : un chargement rapide ne provoque aucun clignotement.
 */
withDefaults(
  defineProps<{
    variant: 'board' | 'tiles' | 'overview';
    /** Nombre de colonnes du kanban (variante `board`). */
    columns?: number;
    /** Rangée d'indicateurs au-dessus du kanban. */
    stats?: boolean;
  }>(),
  { columns: 4, stats: false },
);

/** Nombre de cartes fictives par colonne, pour un rendu moins uniforme. */
const CARDS_PER_COLUMN = [3, 2, 1, 2, 1];
</script>

<template>
  <div class="page-skeleton" role="status" aria-live="polite">
    <span class="visually-hidden">{{ t('common.loading') }}</span>

    <template v-if="variant === 'board'">
      <div v-if="stats" class="page-skeleton__stats">
        <div v-for="index in 4" :key="index" class="page-skeleton__card">
          <SkeletonBlock width="55%" height="11px" />
          <SkeletonBlock width="35%" height="30px" />
          <SkeletonBlock width="45%" height="11px" />
        </div>
      </div>
      <SkeletonBlock class="page-skeleton__bar" height="40px" radius="8px" />
      <div class="page-skeleton__board" :style="{ '--columns': columns }">
        <div v-for="column in columns" :key="column" class="page-skeleton__column">
          <SkeletonBlock width="45%" height="13px" />
          <div
            v-for="card in CARDS_PER_COLUMN[column - 1] ?? 1"
            :key="card"
            class="page-skeleton__card page-skeleton__card--small"
          >
            <SkeletonBlock width="80%" />
            <SkeletonBlock width="40%" height="11px" />
          </div>
        </div>
      </div>
    </template>

    <div v-else-if="variant === 'tiles'" class="page-skeleton__card">
      <SkeletonBlock width="25%" height="16px" />
      <div class="page-skeleton__tiles">
        <div v-for="index in 8" :key="index" class="page-skeleton__tile">
          <SkeletonBlock width="34px" height="34px" radius="9px" />
          <SkeletonBlock width="60%" />
          <SkeletonBlock width="40%" height="11px" />
        </div>
      </div>
    </div>

    <template v-else>
      <SkeletonBlock height="38px" radius="10px" />
      <SkeletonBlock class="page-skeleton__bar" height="46px" radius="10px" />
      <div class="page-skeleton__stats">
        <div v-for="index in 4" :key="index" class="page-skeleton__card">
          <SkeletonBlock width="50%" height="11px" />
          <SkeletonBlock width="35%" height="30px" />
          <SkeletonBlock width="60%" height="11px" />
        </div>
      </div>
      <div class="page-skeleton__card page-skeleton__wide">
        <SkeletonBlock width="30%" height="16px" />
        <SkeletonBlock height="150px" radius="9px" />
      </div>
      <div class="page-skeleton__split">
        <div class="page-skeleton__card">
          <SkeletonBlock width="35%" height="16px" />
          <SkeletonBlock v-for="index in 5" :key="index" height="20px" />
        </div>
        <div class="page-skeleton__card">
          <SkeletonBlock width="45%" height="16px" />
          <SkeletonBlock v-for="index in 3" :key="index" height="20px" />
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.page-skeleton {
  display: flex;
  flex-direction: column;
  gap: $space-16;
  margin-top: $space-16;
  opacity: 0;
  animation: appear $duration-page $easing-base 0.15s forwards;
}

@keyframes appear {
  to {
    opacity: 1;
  }
}

.page-skeleton__card {
  display: flex;
  flex-direction: column;
  gap: $space-12;
  background: var(--card-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  padding: $space-18;

  &--small {
    padding: $space-12;
    gap: $space-8;
    border-radius: $radius-md;
  }
}

.page-skeleton__stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: $space-14;

  @include below($breakpoint-tablet) {
    grid-template-columns: repeat(2, 1fr);
  }
}

.page-skeleton__board {
  display: grid;
  grid-template-columns: repeat(var(--columns), minmax($kanban-column-min-width, 1fr));
  gap: $space-14;
  overflow: hidden;
  align-items: start;
}

.page-skeleton__column {
  @include tint-cycle;

  display: flex;
  flex-direction: column;
  gap: $space-10;
  background: var(--tint, var(--sidebar-background));
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  padding: $space-12;
  min-height: $kanban-column-min-height;
}

.page-skeleton__tiles {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(170px, 1fr));
  gap: $space-12;
}

.page-skeleton__tile {
  display: flex;
  flex-direction: column;
  gap: $space-10;
  border: $border-width solid var(--color-border);
  border-radius: $radius-md;
  padding: $space-14;
}

.page-skeleton__split {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: $space-16;

  @include below($breakpoint-split) {
    grid-template-columns: 1fr;
  }
}
</style>
