<script setup lang="ts">
import { computed } from 'vue';
import StoredImage from '@/features/files/StoredImage.vue';
import { t } from '@/i18n';
import type { Upgrade } from '@/services/api/garageApi';
import { formatMoney } from '@/utils/format';
import { priorityLabel, upgradeCategoryLabel } from './garageLabels';

/** Carte d'une amélioration dans le kanban. */
const props = defineProps<{ upgrade: Upgrade }>();
const emit = defineEmits<{ open: [] }>();

const cover = computed(() =>
  props.upgrade.files.find((file) => file.contentType.startsWith('image/')),
);
/** Le coût réel remplace l'estimation dès qu'il est connu. */
const cost = computed(() => props.upgrade.actualCost ?? props.upgrade.estimatedCost);
</script>

<template>
  <article class="upgrade" @click="emit('open')">
    <div v-if="cover" class="upgrade__photo">
      <StoredImage :file-id="cover.id" :alt="upgrade.title" />
    </div>
    <button type="button" class="upgrade__title" @click.stop="emit('open')">
      {{ upgrade.title }}
    </button>
    <div class="upgrade__meta">
      <span class="tag">{{ upgradeCategoryLabel(upgrade.category) }}</span>
      <span v-if="upgrade.priority === 'HIGH'" class="tag warn">{{
        priorityLabel(upgrade.priority)
      }}</span>
      <b v-if="cost !== null" class="tabular">{{ formatMoney(cost) }}</b>
    </div>
    <a
      v-if="upgrade.productUrl"
      :href="upgrade.productUrl"
      target="_blank"
      rel="noopener noreferrer"
      class="upgrade__link"
      @click.stop
      >{{ t('garage.upgrades.product') }} ↗</a
    >
  </article>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.upgrade {
  display: grid;
  gap: $space-6;
  padding: $space-12;
  overflow: hidden;
  background: var(--input-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-column;

  &:hover {
    border-color: var(--color-border-stronger);
  }
}

.upgrade__photo {
  height: 96px;
  margin: (-$space-12) (-$space-12) $space-4;
}

.upgrade__title {
  padding: 0;
  text-align: left;
  font-weight: $font-weight-semibold;
  background: none;
  border: 0;

  &:hover {
    color: var(--color-primary-light);
  }
}

.upgrade__meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;

  b {
    margin-left: auto;
  }
}

.upgrade__link {
  font-size: $font-size-12;
  color: var(--color-info);
}
</style>
