<script setup lang="ts">
import { navigationItems } from '@/router/routes';

defineProps<{
  /** Barre repliée : seuls les glyphes sont visibles, le libellé passe en infobulle. */
  collapsed: boolean;
}>();
</script>

<template>
  <nav class="nav" :class="{ 'nav--collapsed': collapsed }">
    <small class="nav__section">ESPACE</small>
    <RouterLink
      v-for="item in navigationItems"
      :key="item.name"
      :to="item.path"
      class="nav__item"
      active-class=""
      exact-active-class="nav__item--active"
      :aria-label="item.label"
      :title="collapsed ? item.label : undefined"
    >
      <i>{{ item.glyph }}</i><span class="nav__label">{{ item.label }}</span>
    </RouterLink>
  </nav>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.nav__item {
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
    background: var(--sidebar-active-item-background);
    color: var(--color-primary-light);
  }

  i {
    font-style: normal;
    display: inline-block;
    width: 1.6em;
    flex-shrink: 0;
  }

  .nav--collapsed & {
    justify-content: center;
    padding-inline: 0;

    i {
      width: auto;
    }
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

@include below($breakpoint-mobile) {
  .nav,
  .nav--collapsed {
    display: flex;
    overflow: auto;
  }

  .nav__section,
  .nav--collapsed .nav__section {
    display: none;
  }

  .nav__item,
  .nav--collapsed .nav__item {
    gap: $space-8;
    padding: $space-9 $space-13;
  }

  .nav--collapsed .nav__label {
    display: inline;
  }
}
</style>
