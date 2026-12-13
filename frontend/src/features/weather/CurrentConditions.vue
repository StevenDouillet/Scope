<script setup lang="ts">
import { computed } from 'vue';
import StatBox from '@/components/ui/StatBox.vue';
import { useWeather } from './useWeather';
import WeatherIcon from './WeatherIcon.vue';

const { forecast, condition, today } = useWeather();
const current = computed(() => forecast.value?.current);
const round = (value: number | undefined): number | string =>
  value === undefined ? '--' : Math.round(value);
</script>

<template>
  <div class="now">
    <div class="box now__hero">
      <div class="now__icon"><WeatherIcon :kind="condition?.icon ?? 'cloud'" :size="48" /></div>
      <div>
        <small>{{ condition?.label ?? '—' }}</small>
        <div class="now__metric tabular">{{ round(current?.temperature) }}<small>°C</small></div>
        <small v-if="today">min {{ round(today.min) }}° · max {{ round(today.max) }}°</small>
        <small v-else>min — · max —</small>
      </div>
    </div>
    <div class="now__stats">
      <StatBox label="Ressenti" :value="round(current?.apparentTemperature)" unit="°" />
      <StatBox label="Humidité" :value="round(current?.humidity)" unit="%" />
      <StatBox label="Vent" :value="round(current?.windSpeed)" unit="km/h" />
      <StatBox label="Pluie" :value="today?.precipitationProbability ?? '--'" unit="%" />
    </div>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.now {
  display: flex;
  flex-direction: column;
  gap: $space-12;
}

.now__hero {
  display: flex;
  align-items: center;
  gap: $space-18;
  padding: $space-18;
}

.now__icon {
  color: var(--color-primary);
  display: flex;
}

.now__metric {
  font-size: $font-size-38;
  font-weight: $font-weight-strong;
  letter-spacing: -1px;
  margin: $space-4 0;

  small {
    font-size: $font-size-13;
    font-weight: $font-weight-normal;
    margin-left: $space-4;
    letter-spacing: 0;
  }
}

.now__stats {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: $space-12;
}
</style>
