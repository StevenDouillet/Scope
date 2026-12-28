<script setup lang="ts">
import { ref } from 'vue';
import FormModal from '@/components/form/FormModal.vue';
import NumberField from '@/components/form/NumberField.vue';
import TextField from '@/components/form/TextField.vue';
import { t } from '@/i18n';
import { garageApi, type VehicleCard } from '@/services/api/garageApi';
import { today } from './garageDialogs';

/** Relevé de kilométrage ; un second relevé le même jour corrige le premier. */
const props = defineProps<{ vehicle: VehicleCard }>();
const emit = defineEmits<{ saved: []; close: [] }>();

const readOn = ref<string | null>(today());
const mileageKm = ref(props.vehicle.mileageKm);

const save = () =>
  garageApi.updateMileage(props.vehicle.id, readOn.value ?? today(), mileageKm.value ?? 0);
</script>

<template>
  <FormModal
    :title="t('garage.mileage.title')"
    :save="save"
    @saved="emit('saved')"
    @close="emit('close')"
  >
    <NumberField v-model="mileageKm" required :label="t('garage.mileage.label')" unit="km" />
    <TextField
      v-model="readOn"
      type="date"
      required
      :max="today()"
      :label="t('garage.mileage.readOn')"
    />
  </FormModal>
</template>
