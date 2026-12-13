<script setup lang="ts">
import AppCard from '@/components/ui/AppCard.vue';
import { useWeather } from './useWeather';
import WeekList from './WeekList.vue';

const { forecast } = useWeather();
</script>

<template>
  <AppCard title="Prévisions sur 7 jours" subtitle="Températures min / max et risque de pluie">
    <WeekList v-if="forecast" :days="forecast.daily" detailed />
    <div v-else class="empty">Aucune prévision disponible.</div>
  </AppCard>
</template>
