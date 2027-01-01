<script setup lang="ts">
import { computed } from 'vue';
import wordmark from '@/assets/brand/scope-wordmark.png';

/**
 * Texte « Scope » du logo, découpé dans le fichier fourni
 * (`src/assets/brand/scope-logo-source.webp`), à placer juste après `ScopeLogo`.
 *
 * `size` est la taille du losange voisin : hauteur, écart et décalage vertical
 * reprennent les proportions du logo d'origine (losange de 348 px, texte de
 * 332 px, 67 px d'écart, texte centré 22 px plus bas que le losange).
 */
const props = withDefaults(defineProps<{ size?: number }>(), { size: 24 });

const style = computed(() => ({
  height: `${String(props.size * (332 / 348))}px`,
  marginLeft: `${String(props.size * (67 / 348))}px`,
  top: `${String(props.size * (22 / 348))}px`,
}));
</script>

<template>
  <img class="wordmark" :src="wordmark" alt="Scope" :style="style" />
</template>

<style scoped lang="scss">
.wordmark {
  filter: var(--wordmark-filter);
  position: relative;
  width: auto;
  flex-shrink: 0;
  user-select: none;
  -webkit-user-drag: none;
}
</style>
