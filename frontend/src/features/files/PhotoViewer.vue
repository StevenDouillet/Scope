<script setup lang="ts">
import { computed, ref } from 'vue';
import AppModal from '@/components/ui/AppModal.vue';
import { useEventListener } from '@/composables/useEventListener';
import { t } from '@/i18n';
import type { StoredFile } from '@/services/api/filesApi';
import StoredImage from './StoredImage.vue';

/** Photos en grand, avec passage de l'une à l'autre (boutons ou flèches du clavier). */
const props = defineProps<{
  photos: readonly StoredFile[];
  /** Identifiant de la première photo affichée. */
  start: string;
}>();

const emit = defineEmits<{ close: [] }>();

const index = ref(
  Math.max(
    0,
    props.photos.findIndex((photo) => photo.id === props.start),
  ),
);
const photo = computed(() => props.photos[index.value]);

function step(offset: number): void {
  const count = props.photos.length;
  index.value = (index.value + offset + count) % count;
}

useEventListener(window, 'keydown', (event: KeyboardEvent) => {
  if (event.key === 'ArrowLeft') step(-1);
  if (event.key === 'ArrowRight') step(1);
});
</script>

<template>
  <AppModal v-if="photo" :title="photo.name" wide @close="emit('close')">
    <div class="viewer"><StoredImage :file-id="photo.id" :alt="photo.name" /></div>
    <div v-if="photos.length > 1" class="viewer__nav">
      <button type="button" :aria-label="t('files.previous')" @click="step(-1)">←</button>
      <small class="tabular">{{ index + 1 }} / {{ photos.length }}</small>
      <button type="button" :aria-label="t('files.next')" @click="step(1)">→</button>
    </div>
  </AppModal>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.viewer {
  height: min(70vh, 640px);
  border-radius: $radius-md;
  background: var(--color-background);
  overflow: hidden;

  :deep(img) {
    object-fit: contain;
  }
}

.viewer__nav {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-14;
  margin-top: $space-12;
}
</style>
