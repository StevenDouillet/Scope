<script setup lang="ts">
import { computed } from 'vue';
import { t } from '@/i18n';
import { tagHue, type Tag } from './tags';

const props = defineProps<{
  tag: Tag;
  /** Nombre d'éléments (barre d'étiquettes) ; absent sur les cartes. */
  count?: number;
  /** Étiquette actuellement utilisée comme filtre. */
  active?: boolean;
}>();

const emit = defineEmits<{
  /** Demande d'activer ou de retirer le filtre sur cette étiquette. */
  toggle: [key: string];
}>();

const hue = computed(() => tagHue(props.tag.key));
</script>

<template>
  <button
    type="button"
    class="chip"
    :class="{ 'chip--active': active }"
    :style="{ '--tag-hue': hue }"
    :title="t('tags.filterOn', { tag: tag.label })"
    :aria-pressed="active"
    @click.stop="emit('toggle', tag.key)"
  >
    {{ tag.label }}<span v-if="count !== undefined" class="chip__count">{{ count }}</span>
  </button>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

// Couleurs dérivées de la teinte de l'étiquette.
.chip {
  font-size: $font-size-11;
  font-weight: $font-weight-semibold;
  padding: $space-3 $space-8;
  border-radius: $radius-xs;
  border: $border-width solid transparent;
  background: hsl(var(--tag-hue) var(--tag-tint));
  color: hsl(var(--tag-hue) var(--tag-tint-text));
  line-height: 1.4;
  flex-shrink: 0;

  &:hover,
  &.chip--active {
    border-color: hsl(var(--tag-hue) var(--tag-tint-border));
  }
}

.chip__count {
  margin-left: $space-6;
  opacity: 0.7;
}
</style>
