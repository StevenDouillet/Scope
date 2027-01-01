<script setup lang="ts">
/** Rangée d'indicateurs : libellé, grande valeur, précision. */
defineProps<{
  metrics: readonly {
    label: string;
    value: string | number;
    detail?: string;
    /** Valeur qui demande une action. */
    tone?: 'warn' | 'danger';
  }[];
}>();
</script>

<template>
  <div class="metrics" :style="{ '--columns': metrics.length }">
    <div v-for="metric in metrics" :key="metric.label" class="metrics__card">
      <small>{{ metric.label }}</small>
      <div
        class="metrics__value tabular"
        :class="metric.tone ? `metrics__value--${metric.tone}` : undefined"
      >
        {{ metric.value }}
      </div>
      <small class="accent">{{ metric.detail }}</small>
    </div>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.metrics {
  display: grid;
  grid-template-columns: repeat(var(--columns), 1fr);
  gap: $space-14;

  @include below($breakpoint-tablet) {
    grid-template-columns: repeat(2, 1fr);
  }
}

.metrics__card {
  @include tint-cycle;

  background: var(--tint, var(--card-background));
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  box-shadow: var(--card-shadow);
  padding: $space-18;
  min-width: 0;

  .accent {
    color: var(--tint-ink, var(--color-primary));
  }

  // Nombre impair sur deux colonnes : la dernière carte occupe toute la ligne.
  @include below($breakpoint-tablet) {
    &:last-child:nth-child(odd) {
      grid-column: 1 / -1;
    }
  }
}

.metrics__value {
  font-family: var(--font-family-heading);
  font-variation-settings: var(--heading-variation);
  font-size: $font-size-32;
  font-weight: $font-weight-strong;
  margin: $space-10 0;
  white-space: nowrap;

  // Cinq cartes et des montants : un peu plus petit pour tenir.
  @include below($breakpoint-wide) {
    font-size: $font-size-23;
  }
}

.metrics__value--warn {
  color: var(--color-warning);
}

.metrics__value--danger {
  color: var(--color-danger-text);
}
</style>
