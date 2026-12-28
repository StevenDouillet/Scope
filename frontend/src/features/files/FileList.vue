<script setup lang="ts">
import { ref } from 'vue';
import { t } from '@/i18n';
import { isImage, type StoredFile } from '@/services/api/filesApi';
import { useToastStore } from '@/stores/toast';
import { formatFileSize } from '@/utils/format';
import { downloadFile, saveAs, urlOf } from './fileAccess';
import PhotoViewer from './PhotoViewer.vue';

/** Fichiers joints : clic pour voir, bouton pour télécharger. */
const props = defineProps<{ files: readonly StoredFile[] }>();

const toast = useToastStore();
/** Photo ouverte en grand, parmi les images de la liste. */
const viewing = ref<string | null>(null);

async function view(file: StoredFile): Promise<void> {
  if (isImage(file)) {
    viewing.value = file.id;
    return;
  }
  // Onglet ouvert dès le clic : après le chargement, il serait bloqué comme fenêtre surgissante.
  const tab = window.open('', '_blank');
  try {
    const url = await urlOf(file);
    if (tab) tab.location.href = url;
    else saveAs(url, file.name);
  } catch {
    tab?.close();
    toast.notify(t('files.unavailable'));
  }
}

async function download(file: StoredFile): Promise<void> {
  try {
    await downloadFile(file);
  } catch {
    toast.notify(t('files.unavailable'));
  }
}
</script>

<template>
  <ul v-if="props.files.length" class="file-list">
    <li v-for="file in props.files" :key="file.id">
      <button type="button" class="file-list__open" :title="file.name" @click="view(file)">
        <span aria-hidden="true">{{ isImage(file) ? '🖼' : '📄' }}</span>
        <span class="file-list__name">{{ file.name }}</span>
        <small>{{ formatFileSize(file.size) }}</small>
      </button>
      <button
        type="button"
        class="file-list__download"
        :aria-label="t('files.download', { name: file.name })"
        :title="t('files.download', { name: file.name })"
        @click="download(file)"
      >
        ↓
      </button>
    </li>
  </ul>
  <PhotoViewer
    v-if="viewing"
    :photos="props.files.filter(isImage)"
    :start="viewing"
    @close="viewing = null"
  />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.file-list {
  display: flex;
  flex-wrap: wrap;
  gap: $space-8;
  margin: 0;
  padding: 0;
  list-style: none;

  li {
    display: flex;
    max-width: 100%;
  }
}

.file-list__open {
  display: flex;
  align-items: center;
  gap: $space-6;
  min-width: 0;
  padding: $space-6 $space-10;
  font-size: $font-size-12;
  border-radius: $radius-sm 0 0 $radius-sm;
}

.file-list__name {
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-list__download {
  margin-left: -1px;
  padding: $space-6 $space-9;
  font-size: $font-size-12;
  border-radius: 0 $radius-sm $radius-sm 0;
}

@include touch {
  .file-list button {
    min-height: $touch-target-size;
  }
}
</style>
