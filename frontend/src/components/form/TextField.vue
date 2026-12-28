<script setup lang="ts">
/** Champ de texte ou de date ; vide, il vaut `null`. */
const props = withDefaults(
  defineProps<{
    label: string;
    type?: 'text' | 'date' | 'url';
    /** Zone de texte sur plusieurs lignes. */
    multiline?: boolean;
    required?: boolean;
    maxlength?: number;
    max?: string;
    placeholder?: string;
  }>(),
  { type: 'text', maxlength: 200, max: undefined, placeholder: undefined },
);

const model = defineModel<string | null>({ required: true });

function onInput(event: Event): void {
  model.value = (event.target as HTMLInputElement | HTMLTextAreaElement).value || null;
}
</script>

<template>
  <label class="field">
    <span>{{ label }}</span>
    <textarea
      v-if="multiline"
      rows="3"
      maxlength="10000"
      :value="model ?? ''"
      :placeholder="placeholder"
      @input="onInput"
    ></textarea>
    <input
      v-else
      :type="props.type"
      :value="model ?? ''"
      :required="required"
      :maxlength="props.type === 'date' ? undefined : maxlength"
      :max="max"
      :placeholder="placeholder"
      @input="onInput"
    />
  </label>
</template>

<style scoped lang="scss">
textarea {
  resize: vertical;
}
</style>
