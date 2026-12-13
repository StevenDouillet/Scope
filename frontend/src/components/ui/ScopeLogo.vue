<script setup lang="ts">
/** Emblème de Scope : losange ouvert et cœur plein, à la couleur d'accent. */
withDefaults(defineProps<{ size?: number }>(), { size: 24 });
</script>

<template>
  <svg class="logo" viewBox="0 0 24 24" :width="size" :height="size" aria-hidden="true">
    <path class="logo__frame" d="M12 2.5 21.5 12 12 21.5 2.5 12Z" />
    <path class="logo__core" d="M12 8.2 15.8 12 12 15.8 8.2 12Z" />
  </svg>
</template>

<style scoped lang="scss">
.logo {
  flex-shrink: 0;
}

.logo__frame {
  fill: none;
  stroke: var(--color-primary);
  stroke-width: 2.4;
  stroke-linejoin: round;
}

.logo__core {
  fill: var(--color-primary-light);
}
</style>
