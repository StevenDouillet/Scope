<script setup lang="ts">
import { storeToRefs } from 'pinia';
import { nextTick, ref, useTemplateRef, watch } from 'vue';
import { t } from '@/i18n';
import { useLayoutStore } from '@/stores/layout';
import { searchUrl } from '@/utils/url';

const query = ref('');
const input = useTemplateRef<HTMLInputElement>('input');

// Raccourci `/` : le champ prend le focus dès qu'il est affiché.
const { searchFocusPending } = storeToRefs(useLayoutStore());
watch(
  searchFocusPending,
  async (pending) => {
    if (!pending) return;
    await nextTick();
    input.value?.focus();
    searchFocusPending.value = false;
  },
  { immediate: true },
);

/** Adresse ouverte directement, sinon recherche Google, dans l'onglet courant. */
function submit(): void {
  const text = query.value.trim();
  if (text) window.location.assign(searchUrl(text));
}
</script>

<template>
  <form class="search" autocomplete="off" role="search" @submit.prevent="submit">
    <input
      ref="input"
      v-model="query"
      :placeholder="t('dashboard.search.placeholder')"
      :aria-label="t('dashboard.search.label')"
    />
    <button type="submit" class="primary">{{ t('dashboard.search.submit') }}</button>
  </form>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.search {
  display: flex;
  gap: $space-10;
  margin-bottom: $space-18;
  flex-wrap: wrap;

  input {
    flex: 1;
    min-width: 140px;
  }
}
</style>
