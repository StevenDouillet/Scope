<script setup lang="ts" generic="T extends string">
/** Choix exclusif sous forme de boutons accolés (« 24 heures | 7 jours »). */
defineProps<{
  options: readonly { value: T; label: string }[];
}>();

const model = defineModel<T>({ required: true });
</script>

<template>
  <div class="segmented" role="tablist">
    <button
      v-for="option in options"
      :key="option.value"
      type="button"
      role="tab"
      :aria-selected="option.value === model"
      :class="{ 'segmented--on': option.value === model }"
      @click="model = option.value"
    >
      {{ option.label }}
    </button>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.segmented {
  display: flex;
  gap: $space-6;
  flex-wrap: wrap;
}

button {
  padding: $space-6 $space-11;
  font-size: $font-size-13;
  color: var(--color-text-secondary);
}

.segmented--on {
  background: var(--sidebar-active-item-background);
  color: var(--color-primary-light);
  border-color: var(--color-primary);
}
</style>
