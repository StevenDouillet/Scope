<script setup lang="ts">
import { computed } from 'vue';
import { useWeather } from '@/features/weather/useWeather';
import type { WorkItemStats, WorkItemType } from '@/services/api/workItemsApi';
import { t } from '@/i18n';
import { dayProgress, isoWeek, pad2 } from '@/utils/date';

const props = defineProps<{
  now: Date;
  /** Décomptes renvoyés par le serveur (`GET /work-items/stats`). */
  stats: readonly WorkItemStats[];
}>();

const countOf = (type: WorkItemType, status: string): number =>
  props.stats.find((entry) => entry.type === type)?.byStatus[status] ?? 0;
const openTasks = computed(() => props.stats.find((entry) => entry.type === 'TASK')?.open ?? 0);

const { forecast, condition } = useWeather();

const metrics = computed(() => [
  {
    label: t('dashboard.metrics.temperature'),
    value: forecast.value ? `${String(Math.round(forecast.value.current.temperature))}°C` : '--',
    detail: condition.value?.label ?? t('dashboard.metrics.weatherUnavailable'),
  },
  {
    label: t('dashboard.metrics.openTasks'),
    value: openTasks.value,
    detail: t('dashboard.metrics.openTasksDetail', {
      doing: countOf('TASK', 'DOING'),
      waiting: countOf('TASK', 'WAITING'),
    }),
  },
  {
    label: t('dashboard.metrics.activeProjects'),
    value: countOf('PROJECT', 'ACTIVE'),
    detail: t('dashboard.ideasInReserve', { count: countOf('PROJECT', 'IDEA') }),
  },
  {
    label: t('dashboard.metrics.week'),
    value: t('dashboard.metrics.weekValue', { week: pad2(isoWeek(props.now)) }),
    detail: t('dashboard.metrics.dayProgress', { percent: Math.round(dayProgress(props.now)) }),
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
