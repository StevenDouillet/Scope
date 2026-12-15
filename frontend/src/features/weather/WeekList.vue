<script setup lang="ts">
import { computed } from 'vue';
import type { DailyForecast } from '@/services/api/weatherApi';
import { t } from '@/i18n';
import { intlLocale } from '@/i18n';
import { capitalize, shortDayName } from '@/utils/date';
import { weatherCondition } from './weatherCodes';
import WeatherIcon from './WeatherIcon.vue';

const props = withDefaults(
  defineProps<{
    days: DailyForecast[];
    /** Version page Météo : jour complet, libellé et barre plus large. */
    detailed?: boolean;
  }>(),
  { detailed: false },
);

const low = computed(() => Math.min(...props.days.map((day) => day.min)));
const span = computed(() => Math.max(Math.max(...props.days.map((day) => day.max)) - low.value, 1));

function label(date: string, index: number): string {
  const day = new Date(`${date}T12:00`);
  if (props.detailed) {
    return index === 0
      ? t('deadline.today')
      : capitalize(day.toLocaleDateString(intlLocale(), { weekday: 'long', day: 'numeric' }));
  }
  return index === 0 ? t('weather.todayShort') : shortDayName(day);
}

function rangeStyle(day: DailyForecast): Record<string, string> {
  const left = ((day.min - low.value) / span.value) * 100;
  const right = ((day.max - low.value) / span.value) * 100;
  return { left: `${String(left)}%`, width: `${String(Math.max(right - left, 3))}%` };
}
</script>

<template>
  <div class="week" :class="{ 'week--detailed': detailed }">
    <div v-for="(day, index) in days" :key="day.date" class="week__row">
      <span>{{ label(day.date, index) }}</span>
      <span class="week__icon">
        <WeatherIcon
          :kind="weatherCondition(day.code).icon"
          :size="detailed ? 24 : 20"
          :title="weatherCondition(day.code).label"
        />
      </span>
      <span v-if="detailed" class="week__condition">{{ weatherCondition(day.code).label }}</span>
      <span class="week__temp week__temp--low">{{ Math.round(day.min) }}°</span>
      <div class="week__range"><i :style="rangeStyle(day)"></i></div>
      <span class="week__temp">{{ Math.round(day.max) }}°</span>
      <span class="week__rain">{{ day.precipitationProbability }}%</span>
    </div>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.week {
  display: flex;
  flex-direction: column;
}

.week__row {
  display: grid;
  grid-template-columns: 56px 22px 34px 1fr 34px 42px;
  align-items: center;
  gap: $space-10;
  padding: $space-9 0;
  border-bottom: $border-width solid var(--color-border);

  &:last-child {
    border-bottom: 0;
  }
}

.week--detailed .week__row {
  grid-template-columns: 130px 26px 1fr 40px minmax(120px, 2fr) 40px 52px;
  padding: $space-13 0;
}

// Mobile : la condition en toutes lettres laisse la place à la barre des températures.
@include below($breakpoint-mobile) {
  .week--detailed .week__row {
    grid-template-columns: minmax(0, 1.2fr) 24px 30px minmax(48px, 1fr) 30px 38px;
    gap: $space-8;
    padding: $space-11 0;
  }

  .week--detailed .week__condition {
    display: none;
  }
}

.week__icon {
  color: var(--color-primary);
  display: flex;
}

.week__condition {
  color: var(--color-text-muted);
}

.week__temp {
  font-variant-numeric: tabular-nums;
  text-align: right;
  font-weight: $font-weight-semibold;
}

.week__temp--low {
  color: var(--color-text-muted);
  font-weight: $font-weight-normal;
}

.week__rain {
  font-size: $font-size-12;
  color: var(--color-info);
  text-align: right;
}

.week__range {
  position: relative;
  height: 6px;
  background: var(--color-border);
  border-radius: $radius-md;

  i {
    position: absolute;
    top: 0;
    bottom: 0;
    border-radius: $radius-md;
    background: linear-gradient(90deg, var(--color-info), var(--color-primary));
  }
}
</style>
