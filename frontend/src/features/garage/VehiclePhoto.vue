<script setup lang="ts">
import AppIcon from '@/components/ui/AppIcon.vue';
import StoredImage from '@/features/files/StoredImage.vue';
import { tagHue } from '@/features/workitems/tags';

/** Photo d'un véhicule, ou une silhouette sur une couleur qui lui est propre. */
defineProps<{ vehicleId: string; photoId: string | null; name: string }>();
</script>

<template>
  <div class="photo" :style="{ '--hue': tagHue(vehicleId) }">
    <AppIcon name="car" :size="104" class="photo__placeholder" />
    <StoredImage v-if="photoId" class="photo__image" :file-id="photoId" :alt="name" />
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.photo {
  position: relative;
  display: grid;
  place-items: center;
  width: 100%;
  height: 100%;
  overflow: hidden;
  background: radial-gradient(
    ellipse 75% 60% at 50% 62%,
    hsl(var(--hue) 42% 34%),
    hsl(var(--hue) 40% 17%) 60%,
    hsl(var(--hue) 42% 10%)
  );
}

.photo__placeholder {
  margin-bottom: 6%;
  color: hsl(var(--hue) 65% 82% / 75%);
  stroke-width: 1;
}

.photo__image {
  position: absolute;
  inset: 0;
}
</style>
