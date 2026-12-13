<script setup lang="ts">
/** Petite case chiffrée (« Ressenti 4° »). */
defineProps<{
  label: string;
  value: string | number;
  unit?: string;
}>();
</script>

<template>
  <div class="box">
    <small>{{ label }}</small>
    <div class="stat-box__value tabular">
      {{ value }}<small v-if="unit" class="stat-box__unit">{{ unit }}</small>
    </div>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.stat-box__value {
  font-size: $font-size-22;
  font-weight: $font-weight-strong;
  margin-top: $space-6;
}

.stat-box__unit {
  font-size: $font-size-12;
  font-weight: $font-weight-normal;
  margin-left: $space-4;
}
</style>
