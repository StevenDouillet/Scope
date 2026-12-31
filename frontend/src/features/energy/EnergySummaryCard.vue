<script setup lang="ts">
import { computed, ref } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import { useFreshData } from '@/composables/useFreshData';
import { intlLocale, t } from '@/i18n';
import { energyApi, type EnergyMeter, type EnergyReport } from '@/services/api/energyApi';
import { capitalize, dateOf } from '@/utils/date';
import { formatDate, formatMoney } from '@/utils/format';
import { formatChange, formatKwh, periodLabel } from './energyFormat';

/** Dernier jour mesuré et mois en cours, sur la vue d'ensemble. */

const meter = ref<EnergyMeter | null>();
const month = ref<EnergyReport | null>(null);

async function load(): Promise<void> {
  try {
    const before = await energyApi.status();
    if (before.meter) month.value = await energyApi.report('MONTH');
    meter.value = before.meter;
    if (!before.meter) return;
    const after = await energyApi.sync();
    if (after.meter?.lastDay !== before.meter.lastDay)
      month.value = await energyApi.report('MONTH');
    meter.value = after.meter;
  } catch {
    // La carte garde son dernier état connu ; le reste de la page n'en dépend pas.
  }
}
useFreshData(load);

const rows = computed(() => {
  const report = month.value;
  const lastDay = meter.value?.lastDay;
  if (!report || !lastDay) return [];
  const { cost, changePercent } = report;
  return [
    {
      label: capitalize(
        dateOf(lastDay).toLocaleDateString(intlLocale(), { weekday: 'long', day: 'numeric' }),
      ),
      value: formatKwh(report.points.find((point) => point.start === lastDay)?.value ?? 0),
      detail: '',
    },
    {
      label: periodLabel('MONTH', report),
      value: formatKwh(report.totalWh),
      detail: [
        cost && formatMoney(cost.total),
        changePercent !== null && t('energy.change', { change: formatChange(changePercent) }),
      ]
        .filter(Boolean)
        .join(' · '),
    },
  ];
});
</script>

<template>
  <AppCard
    v-if="meter !== undefined"
    :title="t('energy.title')"
    :subtitle="meter?.lastDay ? t('energy.upTo', { date: formatDate(meter.lastDay) }) : undefined"
  >
    <template #actions>
      <button type="button" @click="$router.push({ name: 'energy' })">
        {{ meter ? t('energy.open') : t('energy.connect') }} →
      </button>
    </template>
    <div v-for="row in rows" :key="row.label" class="line energy-card__row">
      <span
        >{{ row.label }}<small v-if="row.detail">{{ row.detail }}</small></span
      >
      <b class="tabular">{{ row.value }}</b>
    </div>
    <p v-if="!rows.length" class="empty">
      {{ meter ? (meter.problem ?? t('energy.noData')) : t('energy.empty') }}
    </p>
  </AppCard>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.energy-card__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $space-12;

  span {
    display: grid;
    gap: $space-2;
  }
}
</style>
