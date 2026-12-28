<script setup lang="ts">
import NumberField from '@/components/form/NumberField.vue';
import { t } from '@/i18n';
import type { VehicleFeature } from '@/services/api/garageApi';

/** Saisie en kilomètres, absente si le kilométrage n'est pas suivi sur le véhicule. */
defineProps<{
  features: readonly VehicleFeature[];
  /** Libellé propre au contexte (« Tous les (km) »). */
  label?: string;
  placeholder?: string;
}>();

const model = defineModel<number | null>({ required: true });
</script>

<template>
  <NumberField
    v-if="features.includes('MILEAGE')"
    v-model="model"
    :label="label ?? t('garage.mileage.label')"
    :placeholder="placeholder"
    unit="km"
  />
</template>
