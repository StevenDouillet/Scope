<script setup lang="ts">
import { computed } from 'vue';
import type { JobStats } from './jobStatuses';

const props = defineProps<{
  stats: JobStats;
}>();

const metrics = computed(() => {
  const s = props.stats;
  return [
    {
      label: 'Candidatures envoyées',
      value: s.sent,
      detail: `${String(s.total - s.sent)} à postuler`,
    },
    { label: 'En cours', value: s.active, detail: `${String(s.interviews)} en entretien` },
    {
      label: 'Taux de réponse',
      value: `${String(Math.round(s.responseRate))} %`,
      detail: `${String(s.offers)} offre${s.offers > 1 ? 's' : ''}`,
    },
    {
      label: 'À relancer',
      value: s.followUps,
      detail: s.followUps ? 'Sans nouvelles depuis 7 j+' : 'Rien en retard',
      warn: s.followUps > 0,
    },
  ];
});
</script>

<template>
  <div class="job-stats">
    <div v-for="metric in metrics" :key="metric.label" class="job-stats__card">
      <small>{{ metric.label }}</small>
      <div class="job-stats__value tabular" :class="{ 'job-stats__value--warn': metric.warn }">
        {{ metric.value }}
      </div>
      <small class="accent">{{ metric.detail }}</small>
    </div>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.job-stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: $space-14;
  margin-bottom: $space-16;

  @media (max-width: $breakpoint-tablet) {
    grid-template-columns: repeat(2, 1fr);
  }
}

.job-stats__card {
  background: var(--card-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  padding: $space-18;
  min-width: 0;
}

.job-stats__value {
  font-size: $font-size-32;
  font-weight: $font-weight-strong;
  margin: $space-10 0;
}

.job-stats__value--warn {
  color: var(--color-warning);
}
</style>
