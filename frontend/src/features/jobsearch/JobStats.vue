<script setup lang="ts">
import { computed } from 'vue';
import MetricCards from '@/components/ui/MetricCards.vue';
import { t, tn } from '@/i18n';
import type { JobStats } from './jobStatuses';

const props = defineProps<{
  stats: JobStats;
}>();

const metrics = computed(() => {
  const s = props.stats;
  return [
    {
      label: t('jobs.stats.sent'),
      value: s.sent,
      detail: t('jobs.stats.toApply', { count: s.total - s.sent }),
    },
    {
      label: t('jobs.stats.active'),
      value: s.active,
      detail: t('jobs.stats.interviews', { count: s.interviews }),
    },
    {
      label: t('jobs.stats.responseRate'),
      value: `${String(Math.round(s.responseRate))} %`,
      detail: tn('jobs.stats.offers', s.offers),
    },
    {
      label: t('jobs.stats.followUps'),
      value: s.followUps,
      detail: s.followUps ? t('jobs.stats.noNews') : t('jobs.stats.nothingLate'),
      tone: s.followUps > 0 ? ('warn' as const) : undefined,
    },
  ];
});
</script>

<template>
  <MetricCards :metrics="metrics" class="job-stats" />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.job-stats {
  margin-bottom: $space-16;
}
</style>
