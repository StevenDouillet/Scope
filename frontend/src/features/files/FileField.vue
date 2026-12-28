<script setup lang="ts">
import { computed, onBeforeUnmount } from 'vue';
import { t } from '@/i18n';
import { localDraft, type FileDraft } from './fileDraft';
import StoredImage from './StoredImage.vue';

/** Choix de photos et de PDF ; ils sont envoyés à l'enregistrement du formulaire. */
const props = defineProps<{
  label: string;
  /** Une seule photo : en choisir une autre la remplace. */
  single?: boolean;
}>();

const model = defineModel<FileDraft[]>({ required: true });

const PHOTO_TYPES = 'image/png,image/jpeg,image/webp';
const addLabel = computed(() => {
  if (!props.single) return t('files.add');
  return model.value.length ? t('files.changePhoto') : t('files.choosePhoto');
});
const previews = new Map<string, string>();

function previewOf(draft: FileDraft): string | undefined {
  if (!draft.local || !draft.image) return undefined;
  let url = previews.get(draft.key);
  if (!url) {
    url = URL.createObjectURL(draft.local);
    previews.set(draft.key, url);
  }
  return url;
}

function onChosen(event: Event): void {
  const input = event.target as HTMLInputElement;
  const chosen = Array.from(input.files ?? []).map(localDraft);
  if (chosen.length) model.value = props.single ? chosen.slice(0, 1) : [...model.value, ...chosen];
  input.value = ''; // permet de rechoisir le même fichier
}

function remove(key: string): void {
  model.value = model.value.filter((draft) => draft.key !== key);
}

onBeforeUnmount(() => {
  previews.forEach((url) => {
    URL.revokeObjectURL(url);
  });
});
</script>

<template>
  <div class="files">
    <span class="files__label">{{ label }}</span>
    <ul class="files__list">
      <li v-for="draft in model" :key="draft.key" class="files__item" :title="draft.name">
        <img v-if="previewOf(draft)" :src="previewOf(draft)" :alt="draft.name" />
        <StoredImage
          v-else-if="draft.stored && draft.image"
          :file-id="draft.stored.id"
          :alt="draft.name"
        />
        <span v-else class="files__document"
          >📄<small>{{ draft.name }}</small></span
        >
        <button
          type="button"
          class="files__remove"
          :aria-label="t('files.remove', { name: draft.name })"
          @click="remove(draft.key)"
        >
          ✕
        </button>
      </li>
      <li>
        <label class="files__add">
          <span aria-hidden="true">＋</span>{{ addLabel }}
          <input
            type="file"
            :multiple="!props.single"
            :accept="props.single ? PHOTO_TYPES : `${PHOTO_TYPES},application/pdf`"
            class="visually-hidden"
            @change="onChosen"
          />
        </label>
      </li>
    </ul>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.files__label {
  display: block;
  margin-bottom: $space-6;
  font-size: $font-size-12;
  color: var(--color-text-secondary);
}

.files__list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(112px, 1fr));
  gap: $space-8;
  margin: 0;
  padding: 0;
  list-style: none;
}

.files__item,
.files__add {
  position: relative;
  height: 84px;
  border: $border-width solid var(--color-border-strong);
  border-radius: $radius-md;
  background: var(--input-background);
  overflow: hidden;
}

.files__item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.files__document {
  display: grid;
  place-content: center;
  justify-items: center;
  gap: $space-4;
  height: 100%;
  padding: $space-8;

  small {
    max-width: 96px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.files__add {
  display: grid;
  place-content: center;
  justify-items: center;
  border-style: dashed;
  font-size: $font-size-12;
  color: var(--color-text-secondary);
  cursor: pointer;

  &:hover,
  &:focus-within {
    border-color: var(--color-primary);
    color: var(--color-primary-light);
  }
}

.files__remove {
  position: absolute;
  top: $space-4;
  right: $space-4;
  padding: $space-1 $space-7;
  font-size: $font-size-11;
  background: var(--photo-scrim);
}
</style>
