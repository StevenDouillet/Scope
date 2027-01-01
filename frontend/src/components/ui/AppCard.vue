<script setup lang="ts">
/** Carte à titre (vue d'ensemble, raccourcis) : en-tête avec sous-titre et actions. */
defineProps<{
  title: string;
  subtitle?: string;
}>();

defineSlots<{
  default: () => unknown;
  /** Boutons alignés à droite du titre. */
  actions?: () => unknown;
}>();
</script>

<template>
  <section class="card">
    <header class="card__head">
      <div>
        <h2>{{ title }}</h2>
        <small v-if="subtitle" class="card__subtitle">{{ subtitle }}</small>
      </div>
      <div v-if="$slots.actions" class="card__actions"><slot name="actions" /></div>
    </header>
    <slot />
  </section>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.card {
  background: var(--card-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  box-shadow: var(--card-shadow);
  padding: $space-18;
  min-width: 0;
}

.card__head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: $space-12;
  flex-wrap: wrap;
  margin-bottom: $space-16;
}

h2 {
  margin: 0;
}

.card__subtitle {
  display: block;
  margin-top: $space-4;
}

.card__actions {
  display: flex;
  gap: $space-8;
  align-items: center;
  flex-wrap: wrap;
}
</style>
