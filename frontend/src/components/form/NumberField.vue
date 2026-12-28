<script setup lang="ts">
/** Champ numérique ; vide, il vaut `null` et non zéro. */
withDefaults(
  defineProps<{
    label: string;
    /** Unité affichée dans le champ (« km », « € »). */
    unit?: string;
    step?: number;
    min?: number;
    max?: number;
    required?: boolean;
    placeholder?: string;
  }>(),
  { unit: undefined, step: 1, min: 0, max: undefined, placeholder: undefined },
);

const model = defineModel<number | null>({ required: true });

function onInput(event: Event): void {
  const value = (event.target as HTMLInputElement).valueAsNumber;
  model.value = Number.isNaN(value) ? null : value;
}
</script>

<template>
  <label class="field">
    <span>{{ label }}</span>
    <span class="number" :class="{ 'number--unit': unit }">
      <input
        type="number"
        inputmode="decimal"
        :value="model"
        :min="min"
        :max="max"
        :step="step"
        :required="required"
        :placeholder="placeholder"
        @input="onInput"
      />
      <i v-if="unit" aria-hidden="true">{{ unit }}</i>
    </span>
  </label>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.number {
  position: relative;
  display: block;

  input {
    width: 100%;
    appearance: textfield;

    &::-webkit-inner-spin-button {
      display: none;
    }
  }

  i {
    position: absolute;
    top: 50%;
    right: $space-10;
    transform: translateY(-50%);
    font-size: $font-size-12;
    font-style: normal;
    color: var(--color-text-muted);
    pointer-events: none;
  }
}

.number--unit input {
  padding-right: $space-30 + $space-6;
}
</style>
