<script setup lang="ts">
/** Bloc gris animé tenant la place d'un contenu en cours de chargement. */
withDefaults(
  defineProps<{
    width?: string;
    height?: string;
    radius?: string;
  }>(),
  { width: '100%', height: '14px', radius: '6px' },
);
</script>

<template>
  <span class="skeleton" aria-hidden="true" :style="{ width, height, borderRadius: radius }"></span>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.skeleton {
  display: block;
  background:
    linear-gradient(90deg, transparent 0%, var(--skeleton-highlight) 50%, transparent 100%) 0 0 /
      200% 100% no-repeat,
    var(--skeleton-background);
  animation: shimmer 1.4s ease-in-out infinite;

  @media (prefers-reduced-motion: reduce) {
    animation: none;
  }
}

@keyframes shimmer {
  from {
    background-position:
      150% 0,
      0 0;
  }

  to {
    background-position:
      -50% 0,
      0 0;
  }
}
</style>
