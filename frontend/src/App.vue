<script setup lang="ts">
import { computed } from 'vue';
import { useRoute } from 'vue-router';
import AppSidebar from '@/components/layout/AppSidebar.vue';
import AppToast from '@/components/ui/AppToast.vue';
import { useKeyboardShortcuts } from '@/composables/useKeyboardShortcuts';

useKeyboardShortcuts();

const route = useRoute();
/** La page de connexion s'affiche seule, sans la coque de l'application. */
const isStandalone = computed(() => route.meta.public === true);
</script>

<template>
  <RouterView v-if="isStandalone" />
  <div v-else class="shell">
    <AppSidebar />
    <main>
      <div class="content">
        <RouterView v-slot="{ Component, route: current }">
          <div :key="current.path" class="page">
            <component :is="Component" />
          </div>
        </RouterView>
      </div>
    </main>
    <AppToast />
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.shell {
  display: flex;
  min-height: 100vh;

  @include below($breakpoint-mobile) {
    flex-direction: column;
  }
}

main {
  flex: 1;
  min-width: 0;
}

.content {
  padding: $space-30;
  max-width: $content-max-width;
  margin: auto;

  // Mobile : place pour la barre d'onglets fixée en bas.
  @include below($breakpoint-mobile) {
    padding: $space-16 $space-16 calc(#{$tab-bar-height} + #{$safe-area-bottom} + #{$space-24});
  }
}

.page {
  animation: page-in $duration-page $easing-base;
}

@keyframes page-in {
  from {
    opacity: 0;
    transform: translateY(4px);
  }
}
</style>
