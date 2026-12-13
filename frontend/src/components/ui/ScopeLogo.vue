<script setup lang="ts">
import { useId } from 'vue';

/**
 * Emblème de Scope : cadre en losange arrondi et cœur lavande, en dégradé.
 * Même dessin que `src/assets/brand/scope-mark.svg` (source de la favicon et des
 * icônes de l'extension) : toute retouche se fait aux deux endroits.
 * Les couleurs de la marque sont fixes, indépendantes du thème.
 */
withDefaults(defineProps<{ size?: number }>(), { size: 24 });

// Identifiants uniques : plusieurs logos peuvent coexister dans la page.
const id = useId();
const frameGradient = `${id}-frame`;
const coreGradient = `${id}-core`;
</script>

<template>
  <svg class="logo" viewBox="0 0 100 100" :width="size" :height="size" aria-hidden="true">
    <defs>
      <linearGradient :id="frameGradient" x1="0" y1="0" x2="1" y2="0.55">
        <stop offset="0" stop-color="#9c83f3" />
        <stop offset="0.6" stop-color="#8b6ef0" />
        <stop offset="1" stop-color="#4519da" />
      </linearGradient>
      <linearGradient :id="coreGradient" x1="0" y1="0" x2="1" y2="0.4">
        <stop offset="0" stop-color="#e4dafc" />
        <stop offset="0.45" stop-color="#c3b0f7" />
        <stop offset="1" stop-color="#8b6bef" />
      </linearGradient>
    </defs>
    <g transform="rotate(45 50 50)">
      <rect
        x="20.8"
        y="20.8"
        width="58.4"
        height="58.4"
        rx="7.6"
        fill="none"
        :stroke="`url(#${frameGradient})`"
        stroke-width="12.3"
      />
      <rect x="36.4" y="36.4" width="27.2" height="27.2" rx="4.4" :fill="`url(#${coreGradient})`" />
    </g>
  </svg>
</template>

<style scoped lang="scss">
.logo {
  flex-shrink: 0;
}
</style>
