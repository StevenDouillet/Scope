<script setup lang="ts">
import { onMounted, ref, useTemplateRef } from 'vue';
import { t } from '@/i18n';
import { SHORTCUT_NAME_MAX_LENGTH } from './shortcuts';

const emit = defineEmits<{
  add: [name: string, url: string];
  close: [];
}>();

const name = ref('');
const url = ref('');
const nameInput = useTemplateRef<HTMLInputElement>('nameInput');

onMounted(() => nameInput.value?.focus());

function submit(): void {
  if (!name.value.trim() || !url.value.trim()) return;
  emit('add', name.value, url.value);
}
</script>

<template>
  <form class="shortcut-form" autocomplete="off" @submit.prevent="submit">
    <input
      ref="nameInput"
      v-model="name"
      :placeholder="t('shortcuts.name')"
      :aria-label="t('shortcuts.name')"
      required
      :maxlength="SHORTCUT_NAME_MAX_LENGTH"
    />
    <input v-model="url" placeholder="https://…" :aria-label="t('shortcuts.address')" required />
    <button type="submit" class="primary">{{ t('common.save') }}</button>
    <button type="button" @click="emit('close')">{{ t('common.cancel') }}</button>
  </form>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.shortcut-form {
  display: flex;
  gap: $space-10;
  flex-wrap: wrap;
  margin-bottom: $space-18;

  input {
    flex: 1 1 160px;
  }
}
</style>
