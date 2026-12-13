<script setup lang="ts">
import { computed } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import { useNow } from '@/composables/useNow';
import { t } from '@/i18n';
import { longDate } from '@/utils/date';
import { useWeather } from './useWeather';
import WeatherCard from './WeatherCard.vue';
import WeekCard from './WeekCard.vue';

const { place, forecast, condition } = useWeather();
const now = useNow();

const title = computed(() =>
  place.value ? t('weather.page.titleAt', { place: place.value.name }) : t('nav.weather'),
);
const description = computed(() => {
  const date = longDate(now.value);
  return forecast.value && condition.value
    ? `${condition.value.label} · ${String(Math.round(forecast.value.current.temperature))}°C · ${date}`
    : date;
});
</script>

<template>
  <PageHeader :title="title" :description="description" />
  <WeatherCard />
  <div class="full"><WeekCard /></div>
</template>
