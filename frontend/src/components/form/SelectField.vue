<script setup lang="ts" generic="T extends string">
/** Liste déroulante à libellé ; avec `empty`, elle propose aussi « aucun choix » (`null`). */
const props = defineProps<{
  label: string;
  options: readonly { value: T; label: string }[];
  /** Texte de l'absence de choix ; sans lui, un choix est toujours fait. */
  empty?: string;
}>();

const model = defineModel<T | null>({ required: true });

function onChange(event: Event): void {
  const { value } = event.target as HTMLSelectElement;
  model.value = props.options.find((option) => option.value === value)?.value ?? null;
}
</script>

<template>
  <label class="field">
    <span>{{ label }}</span>
    <select :value="model ?? ''" @change="onChange">
      <option v-if="empty !== undefined" value="">{{ empty }}</option>
      <option v-for="option in options" :key="option.value" :value="option.value">
        {{ option.label }}
      </option>
    </select>
  </label>
</template>
