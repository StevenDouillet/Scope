<script setup lang="ts">
import { storeToRefs } from 'pinia';
import { computed } from 'vue';
import { useRoute } from 'vue-router';
import AppIcon from '@/components/ui/AppIcon.vue';
import { t } from '@/i18n';
import { navigationItems } from '@/router/routes';
import { useCountersStore } from '@/stores/counters';
import { useModulesStore } from '@/stores/modules';

const { openTasks, jobFollowUps, garageOverdue, garageDueSoon } = storeToRefs(useCountersStore());
const modules = useModulesStore();

/** Pages des modules activés. */
const items = computed(() =>
  navigationItems.filter((item) => !item.module || modules.isEnabled(item.module)),
);

const route = useRoute();

defineProps<{
  /** Barre repliée : seules les icônes sont visibles, le libellé passe en infobulle. */
  collapsed: boolean;
}>();
</script>

<template>
  <nav class="nav" :class="{ 'nav--collapsed': collapsed }">
    <small class="nav__section">{{ t('nav.section') }}</small>
    <RouterLink
      v-for="item in items"
      :key="item.name"
      :to="item.path"
      class="nav__item"
      :class="{ 'nav__item--active': route.path.startsWith(`${item.path}/`) }"
      active-class=""
      exact-active-class="nav__item--active"
      :aria-label="t(item.label)"
      :title="collapsed ? t(item.label) : undefined"
    >
      <AppIcon :name="item.icon" class="nav__icon" /><span class="nav__label">{{
        t(item.label)
      }}</span
      ><span class="nav__short" aria-hidden="true">{{ t(item.shortLabel ?? item.label) }}</span>
      <span v-if="item.name === 'tasks' && openTasks" class="nav__count">{{ openTasks }}</span>
      <span
        v-if="item.name === 'job-search' && jobFollowUps"
        class="nav__count nav__count--warn"
        :title="t('nav.followUps')"
        >{{ jobFollowUps }}</span
      >
      <span
        v-if="item.name === 'garage' && garageOverdue"
        class="nav__count nav__count--danger"
        :title="t('nav.garageOverdue')"
        >{{ garageOverdue }}</span
      >
      <span
        v-else-if="item.name === 'garage' && garageDueSoon"
        class="nav__count nav__count--warn"
        :title="t('nav.garageDueSoon')"
        >{{ garageDueSoon }}</span
      >
    </RouterLink>
  </nav>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.nav__item {
  @include tint-cycle;

  position: relative;
  display: flex;
  align-items: center;
  border-radius: $radius-sm;
  padding: $space-9 $space-13;
  margin: $space-3 0;
  color: var(--color-text-secondary);
  text-decoration: none;
  white-space: nowrap;

  &:hover {
    color: var(--color-text-primary);
  }

  &--active {
    background: var(--tint, var(--sidebar-active-item-background));
    color: var(--tint-ink, var(--color-primary-light));
  }

  .nav--collapsed & {
    justify-content: center;
    padding-inline: 0;
  }
}

.nav__count {
  margin-left: auto;
  font-size: $font-size-11;
  padding: 1px 7px;
  border-radius: $radius-xs;
  background: var(--color-primary-subtle);
  color: var(--color-primary-tag);

  &--warn {
    background: var(--color-warning-subtle);
    color: var(--color-warning);
  }

  &--danger {
    background: var(--color-danger-subtle);
    color: var(--color-danger-text);
  }

  // Barre repliée : petite pastille en coin.
  .nav--collapsed & {
    position: absolute;
    top: 2px;
    right: 4px;
    margin: 0;
    padding: 0 4px;
    font-size: $font-size-9;
    line-height: 14px;
    min-width: 14px;
    text-align: center;
  }

  .nav--collapsed &--warn,
  .nav--collapsed &--danger {
    top: auto;
    bottom: 2px;
  }
}

.nav__icon {
  color: var(--tint-ink, currentColor);
  margin-right: $space-10;
  opacity: 0.85;

  .nav__item--active & {
    opacity: 1;
  }

  .nav--collapsed & {
    margin-right: 0;
  }
}

.nav__label {
  overflow: hidden;
  text-overflow: ellipsis;

  .nav--collapsed & {
    display: none;
  }
}

.nav__section {
  display: block;
  margin: 0 $space-12 $space-8;
  font-size: $font-size-10;
  letter-spacing: $letter-spacing-section;

  .nav--collapsed & {
    display: none;
  }
}

.nav__short {
  display: none;
}

// Mobile : barre d'onglets fixée en bas de l'écran, icône au-dessus d'un libellé court.
@include below($breakpoint-mobile) {
  .nav,
  .nav--collapsed {
    position: fixed;
    inset: auto 0 0;
    z-index: 20;
    display: grid;
    grid-auto-columns: 1fr;
    grid-auto-flow: column;
    min-height: calc(#{$tab-bar-height} + #{$safe-area-bottom});
    padding: $space-4 $space-4 calc(#{$space-4} + #{$safe-area-bottom});
    background: var(--sidebar-background);
    border-top: $border-width solid var(--color-border);
  }

  .nav__section,
  .nav__label,
  .nav--collapsed .nav__section {
    display: none;
  }

  .nav__item,
  .nav--collapsed .nav__item {
    flex-direction: column;
    justify-content: center;
    gap: $space-3;
    margin: 0;
    padding: $space-4 0;
    min-width: 0;
    font-size: $font-size-10;
    color: var(--color-text-muted);
    -webkit-tap-highlight-color: transparent;
  }

  .nav__item--active,
  .nav--collapsed .nav__item--active {
    background: var(--tint, none);
    color: var(--tint-ink, var(--color-primary-light));
  }

  .nav__icon,
  .nav--collapsed .nav__icon {
    margin: 0;
  }

  .nav__short {
    display: block;
    max-width: 100%;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  // Compteur en pastille au-dessus de l'icône.
  .nav__count,
  .nav--collapsed .nav__count {
    position: absolute;
    top: 2px;
    left: calc(50% + 6px);
    right: auto;
    bottom: auto;
    margin: 0;
    padding: 0 4px;
    font-size: $font-size-9;
    line-height: 14px;
    min-width: 14px;
    text-align: center;
  }
}
</style>
