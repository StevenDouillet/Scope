<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import FormModal from '@/components/form/FormModal.vue';
import NumberField from '@/components/form/NumberField.vue';
import SelectField from '@/components/form/SelectField.vue';
import TextField from '@/components/form/TextField.vue';
import { storedDrafts, uploadDrafts } from '@/features/files/fileDraft';
import FileField from '@/features/files/FileField.vue';
import { t } from '@/i18n';
import {
  garageApi,
  type VehicleDetails,
  type VehicleFeature,
  type VehicleSheet,
  type VehicleUsage,
} from '@/services/api/garageApi';
import { today } from './garageDialogs';
import { CONDITIONS, DRIVETRAINS, FEATURES, FUELS, GEARBOXES, USAGES } from './garageLabels';
import MileageField from './MileageField.vue';

/** Fiche complète d'un véhicule. Marque, modèle et usage suffisent pour l'ajouter. */
const props = defineProps<{ details?: VehicleDetails }>();
const emit = defineEmits<{
  saved: [];
  close: [];
  /** Nouveau véhicule enregistré, pour ouvrir sa fiche. */
  created: [id: string];
}>();

const { details } = props;
const identity = reactive({
  name: null,
  trimLevel: null,
  modelYear: null,
  color: null,
  licensePlate: null,
  vin: null,
  ...details?.identity,
  make: details?.identity.make ?? null,
  model: details?.identity.model ?? null,
});
const specs = reactive({
  powerHp: null,
  fuel: null,
  gearbox: null,
  drivetrain: null,
  ...details?.specs,
});
const finance = reactive({
  purchasedOn: null,
  purchasePrice: null,
  purchaseMileageKm: null,
  estimatedValue: null,
  soldOn: null,
  salePrice: null,
  ...details?.finance,
});
const usage = ref<VehicleUsage | null>(details?.card.usage ?? 'ROAD');
const condition = ref(details?.card.condition ?? 'RUNNING');
const features = ref<VehicleFeature[]>([...(details?.card.features ?? [])]);
const mileageKm = ref(details?.card.mileageKm ?? null);
const notes = ref(details?.notes ?? null);
const photo = ref(storedDrafts(details?.photo ? [details.photo] : []));

/** Suivis proposés par usage, donnés par le serveur. */
const profiles = ref(new Map<VehicleUsage, VehicleFeature[]>());

function applyUsage(): void {
  const proposed = usage.value && profiles.value.get(usage.value);
  if (proposed) features.value = [...proposed];
}

onMounted(async () => {
  try {
    const usages = await garageApi.usages();
    profiles.value = new Map(usages.map((profile) => [profile.usage, profile.features]));
    if (!details) applyUsage();
  } catch {
    // Les suivis restent modifiables un par un.
  }
});

function chooseUsage(next: VehicleUsage | null): void {
  usage.value = next;
  applyUsage();
}

/** Véhicule créé dont la photo a échoué : la nouvelle tentative ne le recrée pas. */
let createdId: string | null = null;

async function save(): Promise<void> {
  const sheet: VehicleSheet = {
    identity: { ...identity, make: identity.make ?? '', model: identity.model ?? '' },
    specs,
    finance,
    usage: usage.value ?? 'ROAD',
    condition: condition.value,
    features: features.value,
    mileageKm: mileageKm.value,
    notes: notes.value,
  };
  const id = details?.card.id ?? createdId;
  if (id) await garageApi.updateVehicle(id, sheet, today());
  else createdId = (await garageApi.createVehicle(sheet, today())).id;

  const [photoId = null] = await uploadDrafts(photo.value);
  const vehicleId = id ?? createdId;
  if (vehicleId && photoId !== (details?.photo?.id ?? null)) {
    await garageApi.setPhoto(vehicleId, photoId);
  }
  if (createdId) emit('created', createdId);
}
</script>

<template>
  <FormModal
    wide
    :title="details ? t('garage.vehicleForm.edit') : t('garage.vehicleForm.new')"
    :save="save"
    @saved="emit('saved')"
    @close="emit('close')"
  >
    <fieldset class="field-group vehicle-form__first">
      <legend>{{ t('garage.vehicleForm.general') }}</legend>
      <div class="field-row">
        <TextField
          v-model="identity.make"
          required
          :maxlength="100"
          :label="`${t('garage.vehicleForm.make')} *`"
          placeholder="BMW"
        />
        <TextField
          v-model="identity.model"
          required
          :maxlength="100"
          :label="`${t('garage.vehicleForm.model')} *`"
          placeholder="M2"
        />
        <TextField
          v-model="identity.trimLevel"
          :maxlength="100"
          :label="t('garage.vehicleForm.trim')"
        />
        <NumberField
          v-model="identity.modelYear"
          :min="1880"
          :max="2100"
          :label="t('garage.vehicleForm.year')"
        />
      </div>
      <div class="field-row">
        <SelectField
          :model-value="usage"
          :options="USAGES"
          :label="`${t('garage.vehicleForm.usage')} *`"
          @update:model-value="chooseUsage"
        />
        <TextField v-model="identity.name" :maxlength="100" :label="t('garage.vehicleForm.name')" />
        <TextField
          v-model="identity.color"
          :maxlength="100"
          :label="t('garage.vehicleForm.color')"
        />
        <TextField
          v-if="features.includes('REGISTRATION')"
          v-model="identity.licensePlate"
          :maxlength="20"
          :label="t('garage.vehicleForm.plate')"
        />
        <TextField v-model="identity.vin" :maxlength="30" :label="t('garage.vehicleForm.vin')" />
      </div>
      <FileField v-model="photo" single :label="t('garage.vehicleForm.photo')" />
    </fieldset>

    <fieldset class="field-group">
      <legend>{{ t('garage.vehicleForm.features') }}</legend>
      <small>{{ t('garage.vehicleForm.featuresHint') }}</small>
      <div class="vehicle-form__features">
        <label v-for="feature in FEATURES" :key="feature.value" class="check">
          <input v-model="features" type="checkbox" :value="feature.value" />{{ feature.label }}
        </label>
      </div>
    </fieldset>

    <fieldset class="field-group">
      <legend>{{ t('garage.vehicleForm.technical') }}</legend>
      <div class="field-row">
        <MileageField v-model="mileageKm" :features="features" />
        <NumberField v-model="specs.powerHp" :label="t('garage.vehicleForm.power')" unit="ch" />
      </div>
      <div class="field-row">
        <SelectField
          v-model="specs.fuel"
          :options="FUELS"
          :empty="t('garage.vehicleForm.unspecified')"
          :label="t('garage.vehicleForm.fuel')"
        />
        <SelectField
          v-model="specs.gearbox"
          :options="GEARBOXES"
          :empty="t('garage.vehicleForm.unspecified')"
          :label="t('garage.vehicleForm.gearbox')"
        />
        <SelectField
          v-model="specs.drivetrain"
          :options="DRIVETRAINS"
          :empty="t('garage.vehicleForm.unspecified')"
          :label="t('garage.vehicleForm.drivetrain')"
        />
      </div>
    </fieldset>

    <fieldset class="field-group">
      <legend>{{ t('garage.vehicleForm.finance') }}</legend>
      <div class="field-row">
        <TextField
          v-model="finance.purchasedOn"
          type="date"
          :label="t('garage.vehicleForm.purchasedOn')"
        />
        <NumberField
          v-model="finance.purchasePrice"
          :step="0.01"
          unit="€"
          :label="t('garage.vehicleForm.purchasePrice')"
        />
        <NumberField
          v-if="features.includes('MILEAGE')"
          v-model="finance.purchaseMileageKm"
          unit="km"
          :label="t('garage.vehicleForm.purchaseMileage')"
        />
        <NumberField
          v-model="finance.estimatedValue"
          :step="0.01"
          unit="€"
          :label="t('garage.vehicleForm.estimatedValue')"
        />
      </div>
      <div class="field-row">
        <TextField v-model="finance.soldOn" type="date" :label="t('garage.vehicleForm.soldOn')" />
        <NumberField
          v-model="finance.salePrice"
          :step="0.01"
          unit="€"
          :label="t('garage.vehicleForm.salePrice')"
        />
      </div>
      <small>{{ t('garage.vehicleForm.soldHint') }}</small>
    </fieldset>

    <fieldset class="field-group">
      <legend>{{ t('garage.vehicleForm.more') }}</legend>
      <SelectField v-model="condition" :options="CONDITIONS" :label="t('garage.condition.label')" />
      <TextField v-model="notes" multiline :label="t('garage.vehicleForm.notes')" />
    </fieldset>
  </FormModal>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.vehicle-form__first {
  padding-top: 0;
  border-top: 0;
}

.vehicle-form__features {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(170px, 1fr));
  gap: $space-10;
}
</style>
