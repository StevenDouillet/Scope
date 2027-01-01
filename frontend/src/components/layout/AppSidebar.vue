<script setup lang="ts">
import { storeToRefs } from 'pinia';
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import NavMenu from '@/components/layout/NavMenu.vue';
import AppIcon from '@/components/ui/AppIcon.vue';
import ScopeLogo from '@/components/ui/ScopeLogo.vue';
import ScopeWordmark from '@/components/ui/ScopeWordmark.vue';
import { useFreshData } from '@/composables/useFreshData';
import { t } from '@/i18n';
import { useCountersStore } from '@/stores/counters';
import { useLayoutStore } from '@/stores/layout';
import { useSessionStore } from '@/stores/session';

/** Taille du losange du logo dans la barre (le texte suit ses proportions). */
const BRAND_SIZE = 26;

const layout = useLayoutStore();
const { sidebarCollapsed: collapsed } = storeToRefs(layout);
const session = useSessionStore();
const router = useRouter();

async function signOut(): Promise<void> {
  await session.signOut();
  await router.push({ name: 'login' });
}

const counters = useCountersStore();
useFreshData(() => counters.refresh());

const toggleLabel = computed(() => (collapsed.value ? t('nav.expand') : t('nav.collapse')));
</script>

<template>
  <aside class="sidebar" :class="{ 'sidebar--collapsed': collapsed }">
    <RouterLink :to="{ name: 'overview' }" class="sidebar__brand" :title="t('nav.home')">
      <ScopeLogo :size="BRAND_SIZE" /><ScopeWordmark class="sidebar__name" :size="BRAND_SIZE" />
    </RouterLink>
    <NavMenu :collapsed="collapsed" />
    <RouterLink
      :to="{ name: 'settings' }"
      class="sidebar__toggle sidebar__settings"
      active-class="sidebar__toggle--active"
      :title="collapsed ? t('nav.settings') : undefined"
      :aria-label="t('nav.settings')"
    >
      <AppIcon name="settings" /><span class="sidebar__name">{{ t('nav.settings') }}</span>
    </RouterLink>
    <button
      type="button"
      class="sidebar__toggle sidebar__signout"
      :title="t('nav.signOut')"
      :aria-label="t('nav.signOut')"
      @click="signOut()"
    >
      <AppIcon name="signOut" /><span class="sidebar__name">{{ t('nav.signOut') }}</span>
    </button>
    <button
      type="button"
      class="sidebar__toggle"
      :title="`${toggleLabel} (B)`"
      :aria-label="toggleLabel"
      :aria-expanded="!collapsed"
      @click="layout.toggleSidebar()"
    >
      <AppIcon :name="collapsed ? 'expand' : 'collapse'" /><span class="sidebar__name">{{
        t('nav.collapseShort')
      }}</span>
    </button>
  </aside>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  width: $sidebar-width;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--sidebar-background);
  border-right: $border-width solid var(--color-border);
  padding: $space-24 $space-15 $space-16;
  overflow: hidden auto;
  transition:
    width $duration-layout $easing-base,
    padding $duration-layout $easing-base;

  &--collapsed {
    width: $sidebar-width-collapsed;
    padding-inline: $space-10;
  }

  @include below($breakpoint-tablet) {
    &:not(.sidebar--collapsed) {
      width: $sidebar-width-medium;
    }
  }

  // Mobile : barre de titre compacte (logo, Réglages, déconnexion) ; le menu devient
  // la barre d'onglets du bas (NavMenu).
  @include below($breakpoint-mobile) {
    &,
    &.sidebar--collapsed,
    &:not(.sidebar--collapsed) {
      z-index: 20;
      height: auto;
      width: auto;
      flex-direction: row;
      align-items: center;
      gap: $space-4;
      padding: calc(#{$space-8} + #{$safe-area-top}) $space-12 $space-8 $space-16;
      border-right: 0;
      border-bottom: $border-width solid var(--color-border);
      background: linear-gradient(var(--status-bar-background), var(--status-bar-background)) top /
        100% $safe-area-top no-repeat var(--sidebar-background);
      overflow: visible;
    }
  }
}

.sidebar__brand {
  display: flex;
  align-items: center;
  color: inherit;
  text-decoration: none;
  border-radius: $radius-sm;
  font-size: $font-size-23;
  font-weight: $font-weight-heavy;
  letter-spacing: $letter-spacing-tight;
  margin: 0 $space-10 $space-28;
  white-space: nowrap;
  overflow: hidden;

  &:focus-visible {
    outline: 2px solid var(--color-primary);
    outline-offset: 4px;
  }

  .sidebar--collapsed & {
    justify-content: center;
    margin-inline: 0;
  }

  @include below($breakpoint-mobile) {
    margin: 0 auto 0 0;
  }
}

.sidebar__name {
  overflow: hidden;
  text-overflow: ellipsis;

  .sidebar--collapsed & {
    display: none;

    @include below($breakpoint-mobile) {
      display: inline;
    }
  }

  // Boutons de la barre de titre mobile : icône seule.
  .sidebar__toggle & {
    @include below($breakpoint-mobile) {
      display: none;
    }
  }
}

.sidebar__toggle {
  display: flex;
  align-items: center;
  gap: $space-10;
  margin: $space-2 0;
  text-decoration: none;
  border: $border-width solid transparent;
  border-radius: $radius-sm;
  background: none;
  border-color: transparent;
  color: var(--color-text-muted);
  padding: $space-9 $space-13;
  font-size: $font-size-13;

  &:hover {
    color: var(--color-text-primary);
    border-color: var(--color-border);
  }

  &--active {
    background: var(--sidebar-active-item-background);
    color: var(--color-primary-light);
  }

  .sidebar--collapsed & {
    justify-content: center;
    padding-inline: 0;
  }

  @include below($breakpoint-mobile) {
    display: none;
  }
}

// Le premier bouton du bas pousse le groupe Réglages / déconnexion / repli en pied de barre.
.sidebar__settings {
  margin-top: auto;
}

.sidebar__settings,
.sidebar__signout {
  @include below($breakpoint-mobile) {
    display: flex;
    justify-content: center;
    width: $touch-target-size;
    height: $touch-target-size;
    margin: 0;
    padding: 0;
  }
}
</style>
