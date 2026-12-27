<script setup lang="ts">
import { onMounted, ref, useTemplateRef } from 'vue';
import { t } from '@/i18n';

/** Saisie d'une nouvelle carte en tête de colonne. Reste ouverte pour en ajouter plusieurs. */
defineProps<{
  label: string;
  maxLength?: number;
}>();

const emit = defineEmits<{
  add: [title: string];
  close: [];
}>();

const title = ref('');
const input = useTemplateRef<HTMLInputElement>('input');

onMounted(() => input.value?.focus());

function submit(): void {
  if (!title.value.trim()) return;
  emit('add', title.value);
  title.value = '';
  input.value?.focus();
}

/** Cliquer ailleurs referme la saisie, sauf si un texte est en cours. */
function onFocusOut(event: FocusEvent): void {
  const form = event.currentTarget;
  const inside = form instanceof Element && form.contains(event.relatedTarget as Node | null);
  if (!inside && !title.value.trim()) emit('close');
}
</script>

<template>
  <form
    class="create-form"
    autocomplete="off"
    @submit.prevent="submit"
    @focusout="onFocusOut"
    @keydown.esc="emit('close')"
  >
    <input
      ref="input"
      v-model="title"
      :placeholder="`${label}…`"
      :aria-label="label"
      :maxlength="maxLength"
    />
    <button type="submit" class="primary">{{ t('common.add') }}</button>
  </form>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.create-form {
  display: flex;
  gap: $space-6;

  input {
    flex: 1;
    min-width: 0;
    padding: $space-8 $space-10;
    font-size: $font-size-13;
  }

  button {
    padding: $space-6 $space-10;
    font-size: $font-size-12;
  }
}
</style>
