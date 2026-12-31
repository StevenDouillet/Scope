<script setup lang="ts">
import { computed } from 'vue';
import BarList from '@/components/charts/BarList.vue';
import ColumnChart from '@/components/charts/ColumnChart.vue';
import AppCard from '@/components/ui/AppCard.vue';
import { t } from '@/i18n';
import type { EnergyPeriod, EnergyReport } from '@/services/api/energyApi';
import { addDays, dateOf, shortDayName } from '@/utils/date';
import { formatDate, formatMoney } from '@/utils/format';
import { formatKwh, formatWatts, hourLabel, meterTime } from './energyFormat';

/** Indices sur les usages : répartition, habitudes, pics et moyennes. */
const props = defineProps<{ period: EnergyPeriod; report: EnergyReport }>();
const emit = defineEmits<{
  /** Voir le détail d'un jour (`AAAA-MM-JJ`). */
  openDay: [day: string];
}>();

/** Un lundi quelconque, pour nommer les jours de la semaine. */
const A_MONDAY = '2026-01-05';

const insights = computed(() => props.report.insights);

const breakdown = computed(() => {
  const parts = insights.value.breakdown;
  if (!parts) return [];
  return (['permanent', 'surges', 'other'] as const).map((key) => ({
    key,
    label: t(`energy.usage.${key}`),
    value: parts[key],
    text: `${String(parts[key])} %`,
    detail: t(`energy.usage.${key}Detail`),
  }));
});

const facts = computed(() => {
  const { projection, knownDays, totalWh, offPeakPercent, baseYearlyCost } = props.report;
  const { highestDay, lowestDay } = insights.value;
  return [
    projection && {
      label: t('energy.facts.projection'),
      value: [formatKwh(projection.wh), projection.cost !== null && formatMoney(projection.cost)]
        .filter(Boolean)
        .join(' · '),
    },
    knownDays > 1 && {
      label: t('energy.facts.average'),
      value: formatKwh(totalWh / knownDays),
    },
    highestDay && {
      label: t('energy.facts.highest'),
      value: formatKwh(highestDay.wh),
      day: highestDay.day,
    },
    lowestDay && {
      label: t('energy.facts.lowest'),
      value: formatKwh(lowestDay.wh),
      day: lowestDay.day,
    },
    offPeakPercent !== null && {
      label: t('energy.facts.offPeak'),
      value: `${String(offPeakPercent)} %`,
    },
    baseYearlyCost !== null && {
      label: t('energy.facts.baseCost'),
      value: formatMoney(baseYearlyCost),
    },
  ].filter((fact) => !!fact);
});

const hourly = computed(() =>
  props.period === 'DAY'
    ? []
    : insights.value.hourlyWatts.map((value, hour) => ({
        key: String(hour),
        label: hourLabel(hour),
        title: `${String(hour)} h – ${String(hour + 1)} h`,
        value,
      })),
);

const weekdays = computed(() =>
  props.period === 'MONTH' || props.period === 'YEAR'
    ? insights.value.weekdayWh.map((value, index) => {
        const name = shortDayName(dateOf(addDays(A_MONDAY, index)));
        return { key: name, label: name, title: name, value };
      })
    : [],
);
</script>

<template>
  <div class="insights">
    <div class="insights__stack">
      <AppCard
        v-if="breakdown.length"
        :title="t('energy.usage.title')"
        :subtitle="
          period === 'DAY' ? undefined : t('energy.usage.basis', { days: insights.detailedDays })
        "
      >
        <BarList :bars="breakdown" />
        <div v-if="insights.habits.length" class="insights__habits">
          <h3>{{ t('energy.habits.title') }}</h3>
          <div v-for="habit in insights.habits" :key="habit.start" class="line">
            <span>{{ habit.start.slice(0, 5) }} → {{ habit.end.slice(0, 5) }}</span>
            <b class="tabular">+{{ formatWatts(habit.watts) }}</b>
          </div>
          <small>{{ t('energy.habits.note') }}</small>
        </div>
        <small class="insights__note">{{ t('energy.usage.note') }}</small>
      </AppCard>

      <AppCard v-if="hourly.length" :title="t('energy.typicalDay')">
        <ColumnChart :label="t('energy.typicalDay')" :columns="hourly" :format="formatWatts" />
      </AppCard>
    </div>
    <div class="insights__stack">
      <AppCard v-if="facts.length" :title="t('energy.facts.title')">
        <div v-for="fact in facts" :key="fact.label" class="line">
          <span
            >{{ fact.label
            }}<button
              v-if="'day' in fact && fact.day"
              type="button"
              class="insights__day"
              @click="emit('openDay', fact.day)"
            >
              {{ shortDayName(dateOf(fact.day)) }} {{ formatDate(fact.day) }}
            </button></span
          >
          <b class="tabular">{{ fact.value }}</b>
        </div>
      </AppCard>

      <AppCard v-if="insights.surges.length" :title="t('energy.surges.title')">
        <component
          :is="period === 'DAY' ? 'div' : 'button'"
          v-for="surge in insights.surges"
          :key="surge.start"
          :type="period === 'DAY' ? undefined : 'button'"
          class="line insights__row"
          @click="period !== 'DAY' && emit('openDay', surge.start.slice(0, 10))"
        >
          <span>
            <template v-if="period !== 'DAY'"
              >{{ shortDayName(dateOf(surge.start.slice(0, 10))) }}
              {{ formatDate(surge.start.slice(0, 10)) }} ·
            </template>
            {{ meterTime(surge.start) }} → {{ meterTime(surge.end) }}
          </span>
          <b class="tabular">{{ formatKwh(surge.wh) }}</b>
        </component>
        <small class="insights__note">{{ t('energy.surges.note') }}</small>
      </AppCard>

      <AppCard v-if="weekdays.length" :title="t('energy.weekdays')">
        <ColumnChart :label="t('energy.weekdays')" :columns="weekdays" :format="formatKwh" />
      </AppCard>
    </div>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.insights {
  display: flex;
  align-items: flex-start;
  gap: $space-16;

  @include below($breakpoint-split) {
    flex-direction: column;
    align-items: stretch;
  }
}

.insights__stack {
  display: grid;
  flex: 1;
  grid-template-columns: minmax(0, 1fr);
  gap: $space-16;
  min-width: 0;

  // Rien à y montrer : l'autre colonne prend toute la largeur.
  &:empty {
    display: none;
  }
}

.insights__habits {
  margin-top: $space-18;

  h3 {
    margin: 0;
  }
}

.insights__note {
  display: block;
  margin-top: $space-12;
}

.insights__row {
  width: 100%;
  color: inherit;
  text-align: left;
  background: none;
  border-width: 0 0 $border-width;
  border-radius: 0;
}

.insights__day {
  padding: 0;
  margin-left: $space-8;
  color: var(--color-primary-light);
  background: none;
  border: 0;
}
</style>
