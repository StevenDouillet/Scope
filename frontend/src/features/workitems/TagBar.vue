<script setup lang="ts">
import { t } from '@/i18n';
import TagChip from './TagChip.vue';
import type { TagCount } from './tags';

defineProps<{
  tags: readonly TagCount[];
}>();

/** Clé de l'étiquette filtrée, ou `null`. */
const active = defineModel<string | null>({ required: true });

function toggle(key: string): void {
  active.value = active.value === key ? null : key;
}
</script>

<template>
  <div v-if="tags.length" class="tag-bar">
    <small>{{ t('tags.label') }}</small>
    <TagChip
      v-for="tag in tags"
      :key="tag.key"
      :tag="tag"
      :count="tag.count"
      :active="active === tag.key"
      @toggle="toggle"
    />
    <button v-if="active" type="button" class="tag-bar__clear" @click="active = null">
      ✕ {{ t('tags.clearFilter') }}
    </button>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.tag-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: $space-8;
  margin-bottom: $space-16;

  small {
    margin-right: $space-4;
  }
}

.tag-bar__clear {
  padding: $space-3 $space-9;
  font-size: $font-size-12;
}
</style>
