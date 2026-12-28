<script setup lang="ts">
import { computed } from 'vue';

/**
 * Barres horizontales comparant des grandeurs de même nature, valeur écrite au bout.
 * Une seule couleur : la longueur porte l'information, le libellé l'identité.
 */
const props = defineProps<{
  bars: readonly { key: string; label: string; value: number; text: string; detail?: string }[];
}>();

const max = computed(() => Math.max(...props.bars.map((bar) => bar.value), 0));
const widthOf = (value: number): string =>
  max.value > 0 ? `${String((value / max.value) * 100)}%` : '0';
</script>

<template>
  <ul class="bars">
    <li v-for="bar in bars" :key="bar.key" :title="`${bar.label} : ${bar.text}`">
      <span class="bars__label">{{ bar.label }}</span>
      <b class="tabular">{{ bar.text }}</b>
      <span class="bars__track"><i :style="{ width: widthOf(bar.value) }"></i></span>
      <small v-if="bar.detail" class="bars__detail">{{ bar.detail }}</small>
    </li>
  </ul>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.bars {
  display: grid;
  gap: $space-14;
  margin: 0;
  padding: 0;
  list-style: none;

  li {
    display: grid;
    grid-template-columns: 1fr auto;
    gap: $space-6 $space-12;
  }
}

.bars__label {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--color-text-secondary);
}

.bars__track {
  grid-column: 1 / -1;
  height: 8px;

  i {
    display: block;
    height: 100%;
    min-width: 2px;
    border-radius: 0 4px 4px 0;
    background: var(--chart-bar);
    transition: width $duration-progress;
  }

  li:hover & i {
    filter: brightness(1.15);
  }
}

.bars__detail {
  grid-column: 1 / -1;
}
</style>
