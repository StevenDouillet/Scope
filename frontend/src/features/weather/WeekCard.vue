<script setup lang="ts">
import AppCard from '@/components/ui/AppCard.vue';
import SkeletonBlock from '@/components/ui/SkeletonBlock.vue';
import { t } from '@/i18n';
import { useWeather } from './useWeather';
import WeekList from './WeekList.vue';

const { forecast, status } = useWeather();
</script>

<template>
  <AppCard :title="t('weather.week.title')" :subtitle="t('weather.week.subtitle')">
    <WeekList v-if="forecast" :days="forecast.daily" detailed />
    <SkeletonBlock v-else-if="status === 'loading'" height="280px" />
    <div v-else class="empty">{{ t('weather.week.empty') }}</div>
  </AppCard>
</template>
