<script setup lang="ts">
defineProps<{
  title: string;
  description?: string;
}>();

defineSlots<{
  /** Boutons d'action alignés à droite du titre. */
  actions?: () => unknown;
}>();
</script>

<template>
  <div class="page-header">
    <div>
      <h1>{{ title }}</h1>
      <p v-if="description" class="muted page-header__description">{{ description }}</p>
    </div>
    <slot name="actions" />
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: $space-15;
  margin-bottom: $space-25;

  @include below($breakpoint-mobile) {
    align-items: flex-start;
    flex-direction: column;
  }
}

.page-header__description {
  margin: 0;
}
</style>
