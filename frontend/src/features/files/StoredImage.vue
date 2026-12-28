<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue';
import { filesApi } from '@/services/api/filesApi';

/**
 * Image privée de l'utilisateur. Sa lecture demande le jeton de session : elle est chargée
 * par l'API puis affichée depuis la mémoire, libérée à la fermeture.
 */
const props = defineProps<{ fileId: string; alt: string }>();

const url = ref<string | null>(null);
let request: AbortController | null = null;

function release(): void {
  request?.abort();
  if (url.value) URL.revokeObjectURL(url.value);
  url.value = null;
}

watch(
  () => props.fileId,
  async (id) => {
    release();
    const current = new AbortController();
    request = current;
    try {
      const blob = await filesApi.content(id, current.signal);
      if (!current.signal.aborted) url.value = URL.createObjectURL(blob);
    } catch {
      // Image indisponible : le fond de l'emplacement reste visible.
    }
  },
  { immediate: true },
);

onBeforeUnmount(release);
</script>

<template>
  <img v-if="url" class="stored-image" :src="url" :alt="alt" draggable="false" />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.stored-image {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  animation: reveal $duration-page $easing-base;
}

@keyframes reveal {
  from {
    opacity: 0;
  }
}
</style>
