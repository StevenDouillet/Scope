<script setup lang="ts">
import { computed } from 'vue';
import { t } from '@/i18n';
import type { VehicleCard } from '@/services/api/garageApi';
import { formatNumber } from '@/utils/format';
import { kmText, modelName, STATUS_ICONS, statusLabel, usageLabel } from './garageLabels';
import VehiclePhoto from './VehiclePhoto.vue';
import VehiclePlate from './VehiclePlate.vue';

/** Carte d'un véhicule : une affiche avec son nom, son statut et ses chiffres. */
const props = defineProps<{ vehicle: VehicleCard }>();

const facts = computed(() => {
  const { mileageKm, powerHp, modelYear } = props.vehicle;
  return [
    { label: t('garage.mileage.label'), value: kmText(mileageKm) },
    {
      label: t('garage.vehicleForm.power'),
      value: powerHp === null ? '' : `${formatNumber(powerHp)} ch`,
    },
    { label: t('garage.vehicleForm.year'), value: modelYear === null ? '' : String(modelYear) },
  ].filter((fact) => fact.value);
});
const inUse = computed(() => props.vehicle.status !== 'SOLD' && !props.vehicle.archived);
</script>

<template>
  <RouterLink
    :to="{ name: 'vehicle', params: { id: vehicle.id } }"
    class="tile"
    :class="{ 'tile--faded': !inUse }"
  >
    <div class="tile__photo">
      <VehiclePhoto :vehicle-id="vehicle.id" :photo-id="vehicle.photoId" :name="vehicle.name" />
      <div class="tile__badges">
        <span>{{
          vehicle.archived
            ? t('garage.archived')
            : `${STATUS_ICONS[vehicle.status]} ${statusLabel(vehicle.status)}`
        }}</span>
        <span>{{ usageLabel(vehicle.usage) }}</span>
      </div>
      <div class="tile__title">
        <div>
          <h3>{{ vehicle.name }}</h3>
          <small v-if="modelName(vehicle)">{{ modelName(vehicle) }}</small>
        </div>
        <VehiclePlate v-if="vehicle.licensePlate" :plate="vehicle.licensePlate" />
      </div>
    </div>
    <dl v-if="facts.length" class="tile__facts">
      <div v-for="fact in facts" :key="fact.label">
        <dt>{{ fact.label }}</dt>
        <dd class="tabular">{{ fact.value }}</dd>
      </div>
    </dl>
  </RouterLink>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.tile {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  color: inherit;
  text-decoration: none;
  background: var(--card-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-xl;
  transition:
    border-color $duration-base,
    box-shadow $duration-base,
    transform $duration-base;

  &:hover,
  &:focus-visible {
    border-color: var(--color-primary);
    outline: none;
    box-shadow: 0 14px 34px var(--modal-shadow-color);
    transform: translateY(-3px);
  }
}

.tile--faded .tile__photo :deep(.photo) {
  filter: grayscale(0.85) brightness(0.75);
}

.tile__photo {
  position: relative;
  aspect-ratio: 16 / 10;

  // La photo s'arrête avant le bord, sous le fondu : pendant l'animation de survol, elle ne
  // peut plus dépasser d'un filet entre l'image et le bas de la carte.
  :deep(.photo) {
    height: calc(100% - 4px);
  }
}

.tile__badges {
  position: absolute;
  inset: $space-12 $space-12 auto;
  display: flex;
  justify-content: space-between;
  gap: $space-8;

  span {
    padding: $space-4 $space-9;
    font-size: $font-size-12;
    font-weight: $font-weight-semibold;
    background: var(--photo-scrim);
    border-radius: $radius-xs;
  }
}

// Le bas de la photo se fond dans la carte : le nom reste lisible sur toutes les images.
.tile__title {
  position: absolute;
  inset: auto 0 0;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: $space-12;
  padding: 64px $space-18 $space-14;
  background: linear-gradient(transparent, var(--card-background) 90%);

  > div {
    min-width: 0;
  }

  h3 {
    margin: 0;
    font-size: $font-size-23;
    line-height: 1.15;
    overflow-wrap: anywhere;
  }

  small {
    color: var(--color-text-secondary);
  }
}

.tile__facts {
  display: flex;
  gap: $space-16;
  margin: 0;
  padding: $space-4 $space-18 $space-16;

  > div {
    flex: 1;
    min-width: 0;

    + div {
      padding-left: $space-16;
      border-left: $border-width solid var(--color-border);
    }
  }

  dt {
    font-size: $font-size-11;
    color: var(--color-text-muted);
  }

  dd {
    margin: $space-2 0 0;
    font-size: $font-size-15;
    font-weight: $font-weight-strong;
    white-space: nowrap;
  }
}
</style>
