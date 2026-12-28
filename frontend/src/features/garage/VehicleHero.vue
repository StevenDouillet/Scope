<script setup lang="ts">
import { computed } from 'vue';
import AppIcon from '@/components/ui/AppIcon.vue';
import DropdownMenu from '@/components/ui/DropdownMenu.vue';
import { t } from '@/i18n';
import type { VehicleDetails } from '@/services/api/garageApi';
import { formatNumber, formatRoundMoney } from '@/utils/format';
import {
  conditionLabel,
  dueLabel,
  dueText,
  kmText,
  modelName,
  STATUS_ICONS,
  statusLabel,
  usageLabel,
} from './garageLabels';
import VehiclePhoto from './VehiclePhoto.vue';
import VehiclePlate from './VehiclePlate.vue';

/** Bandeau compact d'un véhicule : sa photo se fond dans la carte, à côté de l'essentiel. */
const props = defineProps<{ details: VehicleDetails }>();
const emit = defineEmits<{
  edit: [];
  mileage: [];
  archive: [];
  remove: [];
}>();

const card = computed(() => props.details.card);
const year = new Date().getFullYear();

const subtitle = computed(() =>
  [
    modelName(card.value),
    props.details.identity.trimLevel,
    card.value.modelYear,
    usageLabel(card.value.usage),
    card.value.condition === 'RUNNING' ? null : conditionLabel(card.value.condition),
  ]
    .filter(Boolean)
    .join(' · '),
);

const menu = computed(() => [
  {
    value: 'archive' as const,
    label: card.value.archived ? t('garage.unarchive') : t('garage.archive'),
  },
  { value: 'remove' as const, label: t('common.delete'), danger: true },
]);

function onMenu(action: 'archive' | 'remove'): void {
  if (action === 'archive') emit('archive');
  else emit('remove');
}
</script>

<template>
  <header class="hero">
    <div class="hero__photo">
      <VehiclePhoto :vehicle-id="card.id" :photo-id="card.photoId" :name="card.name" />
    </div>

    <div class="hero__content">
      <div class="hero__top">
        <div class="hero__identity">
          <div class="hero__name">
            <h1>{{ card.name }}</h1>
            <VehiclePlate v-if="card.licensePlate" :plate="card.licensePlate" />
            <span v-if="card.archived" class="tag">{{ t('garage.archived') }}</span>
          </div>
          <p>{{ subtitle }}</p>
        </div>
        <div class="hero__tools">
          <button type="button" @click="emit('edit')">✎ {{ t('common.edit') }}</button>
          <DropdownMenu :label="t('garage.actions.more')" :items="menu" @select="onMenu">
            <AppIcon name="more" :size="16" />
          </DropdownMenu>
        </div>
      </div>

      <div class="hero__bottom">
        <dl class="hero__facts">
          <div v-if="card.features.includes('MILEAGE')">
            <dt>{{ t('garage.mileage.label') }}</dt>
            <dd class="tabular">
              <button type="button" :title="t('garage.mileage.title')" @click="emit('mileage')">
                {{ kmText(card.mileageKm) || '—' }} <small>✎</small>
              </button>
            </dd>
          </div>
          <div v-if="card.powerHp !== null">
            <dt>{{ t('garage.vehicleForm.power') }}</dt>
            <dd class="tabular">{{ formatNumber(card.powerHp) }} ch</dd>
          </div>
          <div>
            <dt>{{ t('garage.metrics.spent', { year }) }}</dt>
            <dd class="tabular">{{ formatRoundMoney(card.spentThisYear) }}</dd>
          </div>
        </dl>
        <p class="hero__status" :class="`hero__status--${card.status}`">
          <template v-if="card.nextDue && card.status !== 'SOLD'">
            {{ STATUS_ICONS[card.status] }}
            <span
              ><b>{{ dueLabel(card.nextDue) }}</b
              ><small>{{ dueText(card.nextDue) }}</small></span
            >
          </template>
          <b v-else>{{ STATUS_ICONS[card.status] }} {{ statusLabel(card.status) }}</b>
        </p>
      </div>
    </div>
  </header>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

$photo-width: 400px;
$photo-overlap: 50px; // le texte commence là où la photo s'efface
$photo-height-mobile: 170px;

.hero {
  position: relative;
  min-height: 176px;
  background: var(--card-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-xl;
}

.hero__photo {
  position: absolute;
  inset: 0 auto 0 0;
  width: $photo-width;
  overflow: hidden;
  border-radius: $radius-xl 0 0 $radius-xl;

  // La photo s'efface vers le texte, sans bord net.
  :deep(.photo) {
    mask-image: linear-gradient(to right, #000 55%, transparent);
  }

  @include below($breakpoint-tablet) {
    position: relative;
    width: 100%;
    height: $photo-height-mobile;
    border-radius: $radius-xl $radius-xl 0 0;

    :deep(.photo) {
      mask-image: linear-gradient(to bottom, #000 60%, transparent);
    }
  }
}

.hero__content {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: $space-18;
  min-height: inherit;
  padding: $space-18 $space-18 $space-18 ($photo-width - $photo-overlap);

  @include below($breakpoint-tablet) {
    min-height: 0;
    padding: $space-4 $space-16 $space-16;
  }
}

.hero__top,
.hero__bottom {
  position: relative;
  display: flex;
  justify-content: space-between;
  gap: $space-16;
}

.hero__bottom {
  flex-wrap: wrap;
  align-items: flex-end;
}

.hero__identity {
  min-width: 0;

  h1 {
    margin: 0;
    font-size: $font-size-29;
    line-height: 1.15;
    overflow-wrap: anywhere;
  }

  p {
    margin: $space-6 0 0;
    color: var(--color-text-secondary);
  }
}

.hero__name {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: $space-6 $space-12;
}

.hero__tools {
  display: flex;
  flex-shrink: 0;
  align-items: flex-start;
  gap: $space-6;

  :deep(button) {
    display: flex;
    align-items: center;
    font-size: $font-size-13;
  }

  // Téléphone : les boutons se posent sur la photo, le nom garde toute la largeur.
  @include below($breakpoint-tablet) {
    position: absolute;
    top: calc(#{$space-6} - #{$photo-height-mobile});
    right: calc(#{$space-10} - #{$space-16});

    > button,
    > :deep(.menu > button) {
      background: var(--photo-scrim);
    }
  }
}

.hero__facts {
  display: flex;
  flex-wrap: wrap;
  gap: $space-12 $space-28;
  margin: 0;

  dt {
    font-size: $font-size-12;
    color: var(--color-text-muted);
  }

  dd {
    margin: $space-2 0 0;
    font-size: $font-size-17;
    font-weight: $font-weight-strong;
  }

  button {
    padding: 0;
    font: inherit;
    background: none;
    border: 0;

    &:hover {
      color: var(--color-primary-light);
    }
  }
}

.hero__status {
  --tone: var(--color-border-stronger);

  display: flex;
  align-items: center;
  gap: $space-10;
  margin: 0;
  padding: $space-8 $space-12;
  background: var(--input-background);
  border: $border-width solid var(--tone);
  border-radius: $radius-sm;

  span {
    display: grid;
    gap: $space-2;
  }

  @include below($breakpoint-mobile) {
    width: 100%;
  }
}

.hero__status--DUE_SOON {
  --tone: var(--color-warning-border);
}

.hero__status--OVERDUE {
  --tone: var(--color-danger-border);
}
</style>
