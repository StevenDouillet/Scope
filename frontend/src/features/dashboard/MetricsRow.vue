<script setup lang="ts">
import { computed } from 'vue';
import { useWeather } from '@/features/weather/useWeather';
import { dayProgress, isoWeek, pad2 } from '@/utils/date';

const props = defineProps<{
  now: Date;
  /** Tâches non terminées par statut. */
  taskCounts: { todo: number; doing: number; waiting: number };
  activeProjects: number;
  projectIdeas: number;
}>();

const { forecast, condition } = useWeather();

const metrics = computed(() => [
  {
    label: 'Température',
    value: forecast.value ? `${String(Math.round(forecast.value.current.temperature))}°C` : '--',
    detail: condition.value?.label ?? 'Météo indisponible',
  },
  {
    label: 'Tâches à traiter',
    value: props.taskCounts.todo + props.taskCounts.doing + props.taskCounts.waiting,
    detail: `${String(props.taskCounts.doing)} en cours · ${String(props.taskCounts.waiting)} en attente`,
  },
  {
    label: 'Projets en cours',
    value: props.activeProjects,
    detail: `${String(props.projectIdeas)} idées en réserve`,
  },
  {
    label: 'Semaine',
    value: `S${pad2(isoWeek(props.now))}`,
    detail: `${String(Math.round(dayProgress(props.now)))} % de la journée`,
  },
]);
</script>

<template>
  <div class="metrics">
    <div v-for="metric in metrics" :key="metric.label" class="metrics__card">
      <small>{{ metric.label }}</small>
      <div class="metrics__value tabular">{{ metric.value }}</div>
      <small class="accent">{{ metric.detail }}</small>
    </div>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.metrics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: $space-14;

  @include below($breakpoint-tablet) {
    grid-template-columns: repeat(2, 1fr);
  }
}

.metrics__card {
  background: var(--card-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  padding: $space-18;
  min-width: 0;
}

.metrics__value {
  font-size: $font-size-32;
  font-weight: $font-weight-strong;
  margin: $space-10 0;
}
</style>
