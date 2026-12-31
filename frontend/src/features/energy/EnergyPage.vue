<script setup lang="ts">
import { computed, ref } from 'vue';
import ColumnChart from '@/components/charts/ColumnChart.vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import AppCard from '@/components/ui/AppCard.vue';
import MetricCards from '@/components/ui/MetricCards.vue';
import PageSkeleton from '@/components/ui/PageSkeleton.vue';
import SegmentedControl from '@/components/ui/SegmentedControl.vue';
import { useFreshData } from '@/composables/useFreshData';
import { t } from '@/i18n';
import {
  energyApi,
  type EnergyMeter,
  type EnergyPeriod,
  type EnergyReport,
  type EnergyStatus,
} from '@/services/api/energyApi';
import { useToastStore } from '@/stores/toast';
import { addDays } from '@/utils/date';
import { formatDate, formatMoney } from '@/utils/format';
import {
  formatChange,
  formatKva,
  formatKwh,
  formatWatts,
  meterTime,
  periodLabel,
  reportColumns,
} from './energyFormat';
import MeterDialog from './MeterDialog.vue';
import TariffDialog from './TariffDialog.vue';
import UsageInsights from './UsageInsights.vue';

/** Page Énergie : consommation du compteur par jour, semaine, mois ou année. */

const toast = useToastStore();

const PERIODS = [
  { value: 'DAY', label: t('energy.period.day') },
  { value: 'WEEK', label: t('energy.period.week') },
  { value: 'MONTH', label: t('energy.period.month') },
  { value: 'YEAR', label: t('energy.period.year') },
] as const;

/** `undefined` tant que l'état du compteur n'est pas connu, `null` sans compteur. */
const meter = ref<EnergyMeter | null>();
/** Rapport affiché, avec la période pour laquelle il a été calculé. */
const shown = ref<{ period: EnergyPeriod; report: EnergyReport } | null>(null);
const period = ref<EnergyPeriod>('MONTH');
const failed = ref(false);
const dialog = ref<'meter' | 'tariff' | null>(null);

function openDay(day: string): void {
  period.value = 'DAY';
  navigate('DAY', day);
  window.scrollTo({ top: 0 });
}

const canGoBack = computed(
  () => !!meter.value?.firstDay && !!shown.value && shown.value.report.from > meter.value.firstDay,
);
const canGoForward = computed(
  () => !!meter.value?.lastDay && !!shown.value && shown.value.report.to < meter.value.lastDay,
);
let latest = 0;

/** Lit un rapport ; une réponse dépassée par une demande plus récente est ignorée. */
async function show(next: EnergyPeriod, date?: string): Promise<void> {
  const call = ++latest;
  const report = await energyApi.report(next, date);
  if (call === latest) shown.value = { period: next, report };
}

/** Relit la période affichée ; si c'était la dernière, elle avance avec les nouvelles mesures. */
async function refresh(status: EnergyStatus): Promise<void> {
  const date = canGoForward.value ? shown.value?.report.from : undefined;
  meter.value = status.meter;
  if (status.meter) await show(period.value, date);
}

async function load(): Promise<void> {
  try {
    // Les mesures déjà connues d'abord : Enedis met parfois plusieurs secondes à répondre.
    const before = await energyApi.status();
    await refresh(before);
    failed.value = false;
    if (!before.meter) return;
    const after = await energyApi.sync();
    if (after.meter?.lastDay === before.meter.lastDay) meter.value = after.meter;
    else await refresh(after);
  } catch {
    failed.value = true;
  }
}

useFreshData(load);

function navigate(next: EnergyPeriod, date?: string): void {
  show(next, date).catch(() => {
    toast.notify(t('energy.loadError'));
  });
}

/** Change d'échelle en restant sur le dernier jour connu de la période affichée. */
function changePeriod(next: EnergyPeriod): void {
  period.value = next;
  const to = shown.value?.report.to;
  const last = meter.value?.lastDay;
  navigate(next, to && last && to < last ? to : (last ?? undefined));
}

function step(direction: -1 | 1): void {
  if (!shown.value) return;
  const { from, to } = shown.value.report;
  navigate(period.value, direction < 0 ? addDays(from, -1) : addDays(to, 1));
}

async function onSaved(): Promise<void> {
  dialog.value = null;
  shown.value = null;
  toast.notify(t('common.saved'));
  try {
    await refresh(await energyApi.status());
  } catch {
    failed.value = true;
  }
}

const formatValue = computed(() => (shown.value?.period === 'DAY' ? formatWatts : formatKwh));

const metrics = computed(() => {
  if (!shown.value) return [];
  const { report } = shown.value;
  const { cost, changePercent, peak, baseWatts, knownDays } = report;
  return [
    {
      label: t('energy.total'),
      value: formatKwh(report.totalWh),
      detail:
        changePercent === null
          ? knownDays > 1
            ? t('energy.perDay', { value: formatKwh(report.totalWh / knownDays) })
            : undefined
          : t('energy.change', { change: formatChange(changePercent) }),
    },
    ...(cost
      ? [
          {
            label: t('energy.cost'),
            value: formatMoney(cost.total),
            detail: t('energy.costDetail', { fee: formatMoney(cost.subscription) }),
          },
        ]
      : []),
    ...(baseWatts !== null
      ? [
          {
            label: t('energy.base'),
            value: formatWatts(baseWatts),
            detail: t('energy.baseDetail'),
          },
        ]
      : []),
    ...(peak
      ? [
          {
            label: t('energy.peak'),
            value: formatKva(peak.va),
            detail: `${formatDate(peak.at.slice(0, 10))} · ${meterTime(peak.at)}`,
          },
        ]
      : []),
  ];
});
</script>

<template>
  <PageHeader :title="t('energy.title')" :description="t('energy.description')">
    <template v-if="meter" #actions>
      <div class="energy__actions">
        <button type="button" @click="dialog = 'tariff'">{{ t('energy.tariff.title') }}</button>
        <button type="button" @click="dialog = 'meter'">{{ t('energy.meter') }}</button>
      </div>
    </template>
  </PageHeader>

  <div v-if="failed && !shown" class="box empty" role="alert">{{ t('energy.loadError') }}</div>
  <div v-else-if="meter === null" class="box empty energy__empty">
    <p>{{ t('energy.empty') }}</p>
    <button type="button" class="primary" @click="dialog = 'meter'">
      {{ t('energy.connect') }}
    </button>
  </div>
  <PageSkeleton v-else-if="!meter || !shown" variant="tiles" />
  <div v-else class="energy">
    <p v-if="meter.problem" class="box energy__problem" role="status">{{ meter.problem }}</p>

    <div class="energy__bar">
      <SegmentedControl
        :model-value="period"
        :options="PERIODS"
        @update:model-value="changePeriod"
      />
      <div class="energy__nav">
        <button
          type="button"
          :aria-label="t('energy.previous')"
          :disabled="!canGoBack"
          @click="step(-1)"
        >
          ‹
        </button>
        <b aria-live="polite">{{ periodLabel(shown.period, shown.report) }}</b>
        <button
          type="button"
          :aria-label="t('energy.next')"
          :disabled="!canGoForward"
          @click="step(1)"
        >
          ›
        </button>
      </div>
    </div>

    <MetricCards v-if="shown.report.knownDays" :metrics="metrics" />
    <AppCard :title="shown.period === 'DAY' ? t('energy.power') : t('energy.consumption')">
      <ColumnChart
        v-if="shown.report.points.some((point) => point.value !== null)"
        :label="t('energy.consumption')"
        :columns="reportColumns(shown.period, shown.report)"
        :format="formatValue"
      />
      <p v-else class="empty">
        {{ shown.report.knownDays ? t('energy.noDetail') : t('energy.noData') }}
      </p>
    </AppCard>

    <UsageInsights
      v-if="shown.report.knownDays"
      :period="shown.period"
      :report="shown.report"
      @open-day="openDay"
    />

    <div v-if="!meter.tariff" class="box energy__hint">
      <span>{{ t('energy.tariff.missing') }}</span>
      <button type="button" @click="dialog = 'tariff'">{{ t('energy.tariff.add') }}</button>
    </div>
    <div v-if="!meter.lastLoadDay" class="box energy__hint">
      <span>{{ t('energy.noLoads') }}</span>
      <a
        href="https://mon-compte-particulier.enedis.fr/enregistrement-collecte-donnees"
        target="_blank"
        rel="noopener noreferrer"
        >{{ t('energy.guide.enedisLink') }} ↗</a
      >
    </div>
    <small>{{
      t('energy.source', {
        point: meter.pointId,
        last: meter.lastDay ? formatDate(meter.lastDay) : '—',
        until: formatDate(meter.accessUntil.slice(0, 10)),
      })
    }}</small>
  </div>

  <MeterDialog
    v-if="dialog === 'meter'"
    :meter="meter ?? null"
    @saved="onSaved"
    @close="dialog = null"
  />
  <TariffDialog
    v-if="dialog === 'tariff'"
    :tariff="meter?.tariff ?? null"
    @saved="onSaved"
    @close="dialog = null"
  />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.energy {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: $space-16;
}

.energy__actions {
  display: flex;
  gap: $space-8;
}

.energy__bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: $space-12;
}

.energy__nav {
  display: flex;
  align-items: center;
  gap: $space-10;

  b {
    text-align: center;
  }

  button:disabled {
    opacity: 0.4;
    cursor: default;
  }

  // Le libellé occupe la place restante : les flèches ne bougent pas d'une période à l'autre.
  @include below($breakpoint-mobile) {
    width: 100%;

    b {
      flex: 1;
    }
  }
}

.energy__hint {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: $space-12;
  color: var(--color-text-secondary);

  a {
    color: var(--color-primary-light);
  }
}

.energy__problem {
  margin: 0;
  color: var(--color-warning);
}

.energy__empty p {
  max-width: 520px;
  margin: 0 auto $space-16;
}
</style>
