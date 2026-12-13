<script setup lang="ts">
import { storeToRefs } from 'pinia';
import { computed } from 'vue';
import NavMenu from '@/components/layout/NavMenu.vue';
import { useFreshData } from '@/composables/useFreshData';
import { useCountersStore } from '@/stores/counters';
import { useLayoutStore } from '@/stores/layout';
import { useSessionStore } from '@/stores/session';
import { useRouter } from 'vue-router';

const PRODUCT_NAME = 'Scope';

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

const toggleLabel = computed(() => `${collapsed.value ? 'Déplier' : 'Replier'} la barre latérale`);
</script>

<template>
  <aside class="sidebar" :class="{ 'sidebar--collapsed': collapsed }">
    <div class="sidebar__brand" :title="PRODUCT_NAME">
      <b>◈</b><span class="sidebar__name">{{ PRODUCT_NAME }}</span>
    </div>
    <NavMenu :collapsed="collapsed" />
    <button
      type="button"
      class="sidebar__toggle sidebar__sign-out"
      title="Se déconnecter"
      aria-label="Se déconnecter"
      @click="signOut()"
    >
      <i>⏻</i><span class="sidebar__name">Se déconnecter</span>
    </button>
    <button
      type="button"
      class="sidebar__toggle"
      :title="`${toggleLabel} (B)`"
      :aria-label="toggleLabel"
      :aria-expanded="!collapsed"
      @click="layout.toggleSidebar()"
    >
      <i>{{ collapsed ? '»' : '«' }}</i><span class="sidebar__name">Replier</span>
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

  @include below($breakpoint-mobile) {
    &,
    &.sidebar--collapsed {
      position: static;
      height: auto;
      width: auto;
      padding: $space-12;
      border-right: 0;
      border-bottom: $border-width solid var(--color-border);
    }
  }
}

.sidebar__brand {
  display: flex;
  align-items: center;
  gap: $space-8;
  font-size: $font-size-23;
  font-weight: $font-weight-heavy;
  letter-spacing: $letter-spacing-tight;
  margin: 0 $space-10 $space-28;
  white-space: nowrap;
  overflow: hidden;

  b {
    color: var(--color-primary);
    flex-shrink: 0;
  }

  .sidebar--collapsed & {
    justify-content: center;
    margin-inline: 0;
  }

  @include below($breakpoint-mobile) {
    margin: 0 0 $space-10;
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
}

.sidebar__sign-out {
  margin-top: auto;
}

.sidebar__sign-out + .sidebar__toggle {
  margin-top: 0;
}

.sidebar__toggle {
  margin-top: auto;
  display: flex;
  align-items: center;
  background: none;
  border-color: transparent;
  color: var(--color-text-muted);
  padding: $space-9 $space-13;
  font-size: $font-size-13;

  &:hover {
    color: var(--color-text-primary);
    border-color: var(--color-border);
  }

  i {
    font-style: normal;
    width: 1.6em;
    text-align: left;
  }

  .sidebar--collapsed & {
    justify-content: center;
    padding-inline: 0;

    i {
      width: auto;
    }
  }

  @include below($breakpoint-mobile) {
    display: none;
  }
}
</style>
