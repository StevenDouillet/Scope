<script setup lang="ts">
/**
 * Indique qu'une page n'est pas encore migrée.
 *
 * Temporaire : n'affiche aucune donnée factice (cahier des charges §26) et sera
 * retiré quand la fonctionnalité correspondante sera migrée.
 */
defineProps<{
  /** Phase du plan de migration qui apportera la page. */
  phase: number;
}>();
</script>

<template>
  <div class="box empty">Cette page arrive en phase {{ phase }} de la migration.</div>
</template>
