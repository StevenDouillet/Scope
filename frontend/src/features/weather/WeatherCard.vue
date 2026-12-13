<script setup lang="ts">
import { useFreshData } from '@/composables/useFreshData';
import { computed } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import SegmentedControl from '@/components/ui/SegmentedControl.vue';
import SkeletonBlock from '@/components/ui/SkeletonBlock.vue';
import { t } from '@/i18n';
import { isoTime } from '@/utils/date';
import CurrentConditions from './CurrentConditions.vue';
import { upcomingHours } from './forecast';
import HourlyChart from './HourlyChart.vue';
import RainNotice from './RainNotice.vue';
import { useWeather, type WeatherRange } from './useWeather';
import WeekList from './WeekList.vue';

const RANGES = computed((): readonly { value: WeatherRange; label: string }[] => [
  { value: '24h', label: t('weather.range.day') },
  { value: '7d', label: t('weather.range.week') },
]);

const { status, place, forecast, range, load } = useWeather();

const subtitle = computed(() => {
  if (place.value && forecast.value) {
    const where = `${place.value.name}${place.value.country ? `, ${place.value.country}` : ''}`;
    return t('weather.card.subtitle', {
      place: place.value.approximate ? t('weather.card.approximate', { place: where }) : where,
      time: isoTime(forecast.value.current.time),
    });
  }
  return status.value === 'no-location' ? t('weather.card.noLocation') : t('weather.card.locating');
});
const hours = computed(() => (forecast.value ? upcomingHours(forecast.value, 25) : []));

useFreshData(load);
</script>

<template>
  <AppCard :title="t('weather.card.title')" :subtitle="subtitle">
    <template #actions>
      <SegmentedControl v-model="range" :options="RANGES" />
    </template>

    <div class="weather-card__body">
      <CurrentConditions />
      <div class="box weather-card__panel">
        <template v-if="forecast">
          <HourlyChart v-if="range === '24h'" :points="hours" />
          <template v-else>
            <div class="weather-card__head">
              <span
                >{{ t('weather.card.minMax') }} · <b>{{ t('weather.chart.rain') }}</b></span
              ><span>{{ t('weather.card.sevenDays') }}</span>
            </div>
            <WeekList :days="forecast.daily" />
          </template>
        </template>
        <SkeletonBlock v-else-if="status === 'loading'" height="180px" />
        <div v-else class="empty">{{ t('weather.card.empty') }}</div>
      </div>
    </div>
    <RainNotice />
  </AppCard>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.weather-card__body {
  display: grid;
  grid-template-columns: minmax(240px, 0.9fr) 1.4fr;
  gap: $space-14;

  @media (max-width: 1300px) {
    grid-template-columns: 1fr;
  }
}

.weather-card__panel {
  min-height: 220px;
}

.weather-card__head {
  display: flex;
  justify-content: space-between;
  font-size: $font-size-10;
  letter-spacing: 1.5px;
  color: var(--color-text-muted);
  margin-bottom: $space-4;

  b {
    color: var(--color-info);
    font-weight: $font-weight-semibold;
  }
}
</style>
