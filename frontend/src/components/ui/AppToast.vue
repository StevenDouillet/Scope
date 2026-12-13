<script setup lang="ts">
import { storeToRefs } from 'pinia';
import { useToastStore } from '@/stores/toast';

const { message } = storeToRefs(useToastStore());
</script>

<template>
  <div v-if="message" class="toast" role="status">{{ message }}</div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.toast {
  position: fixed;
  bottom: 22px;
  right: 22px;
  z-index: 10;
  background: var(--toast-background);
  padding: $space-15;
  border-radius: $radius-md;
}
</style>
