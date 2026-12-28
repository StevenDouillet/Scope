<script setup lang="ts">
/** Immatriculation, dessinée comme une plaque. */
defineProps<{ plate: string }>();
</script>

<template>
  <span class="plate">{{ plate }}</span>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

$band-width: 7px;

.plate {
  display: inline-block;
  padding: $space-3 $space-14;
  font-size: $font-size-13;
  font-weight: $font-weight-strong;
  line-height: 1.3;
  letter-spacing: 0.06em;
  white-space: nowrap;
  color: var(--plate-text-color);
  background:
    linear-gradient(var(--plate-band), var(--plate-band)) left / #{$band-width} 100% no-repeat,
    linear-gradient(var(--plate-band), var(--plate-band)) right / #{$band-width} 100% no-repeat,
    var(--plate-background);
  border-radius: $radius-xs;
}
</style>
