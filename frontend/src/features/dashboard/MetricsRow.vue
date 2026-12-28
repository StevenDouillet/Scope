<script setup lang="ts">
import { computed } from 'vue';
import MetricCards from '@/components/ui/MetricCards.vue';
import { useWeather } from '@/features/weather/useWeather';
import type { WorkItemStats, WorkItemType } from '@/services/api/workItemsApi';
import { t } from '@/i18n';
import { useModulesStore } from '@/stores/modules';
import { dayProgress, isoWeek, pad2 } from '@/utils/date';

const props = defineProps<{
  now: Date;
  /** Décomptes renvoyés par le serveur (`GET /work-items/stats`). */
  stats: readonly WorkItemStats[];
}>();

const countOf = (type: WorkItemType, status: string): number =>
  props.stats.find((entry) => entry.type === type)?.byStatus[status] ?? 0;
const openTasks = computed(() => props.stats.find((entry) => entry.type === 'TASK')?.open ?? 0);

const modules = useModulesStore();
const { forecast, condition } = useWeather();

const temperature = computed(() => ({
  label: t('dashboard.metrics.temperature'),
  value: forecast.value ? `${String(Math.round(forecast.value.current.temperature))}°C` : '--',
  detail: condition.value?.label ?? t('dashboard.metrics.weatherUnavailable'),
}));
const tasks = computed(() => ({
  label: t('dashboard.metrics.openTasks'),
  value: openTasks.value,
  detail: t('dashboard.metrics.openTasksDetail', {
    doing: countOf('TASK', 'DOING'),
    waiting: countOf('TASK', 'WAITING'),
  }),
}));
const projects = computed(() => ({
  label: t('dashboard.metrics.activeProjects'),
  value: countOf('PROJECT', 'ACTIVE'),
  detail: t('dashboard.ideasInReserve', { count: countOf('PROJECT', 'IDEA') }),
}));

/** Un indicateur par module activé ; la semaine reste toujours affichée. */
const metrics = computed(() => [
  ...(modules.isEnabled('WEATHER') ? [temperature.value] : []),
  ...(modules.isEnabled('TASKS') ? [tasks.value] : []),
  ...(modules.isEnabled('PROJECTS') ? [projects.value] : []),
  {
    label: t('dashboard.metrics.week'),
    value: t('dashboard.metrics.weekValue', { week: pad2(isoWeek(props.now)) }),
    detail: t('dashboard.metrics.dayProgress', { percent: Math.round(dayProgress(props.now)) }),
  },
]);
</script>

<template>
  <MetricCards :metrics="metrics" />
</template>
