<script setup lang="ts">
import { ICONS, type IconName } from './icons';

/** Icône au trait, de la couleur du texte (`currentColor`), décorative par défaut. */
withDefaults(
  defineProps<{
    name: IconName;
    size?: number;
  }>(),
  { size: 18 },
);
</script>

<template>
  <svg
    class="icon"
    viewBox="0 0 24 24"
    :width="size"
    :height="size"
    aria-hidden="true"
    focusable="false"
  >
    <path v-for="(d, index) in ICONS[name]" :key="index" :d="d" />
  </svg>
</template>

<style scoped lang="scss">
.icon {
  flex-shrink: 0;
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}
</style>
