<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import FormModal from '@/components/form/FormModal.vue';
import NumberField from '@/components/form/NumberField.vue';
import SelectField from '@/components/form/SelectField.vue';
import TextField from '@/components/form/TextField.vue';
import SegmentedControl from '@/components/ui/SegmentedControl.vue';
import { storedDrafts, uploadDrafts } from '@/features/files/fileDraft';
import FileField from '@/features/files/FileField.vue';
import { t } from '@/i18n';
import {
  garageApi,
  type Maintenance,
  type MaintenanceDraft,
  type MaintenanceType,
  type Schedule,
  type VehicleCard,
} from '@/services/api/garageApi';
import { today } from './garageDialogs';
import { MAINTENANCE_TYPES, maintenanceLabel } from './garageLabels';
import MileageField from './MileageField.vue';

/**
 * Enregistre un entretien réalisé. S'il répond à une échéance du même type, elle est proposée
 * d'office : une seule saisie clôt l'échéance, compte la dépense et prépare la suivante.
 */
const props = defineProps<{
  vehicle: VehicleCard;
  record?: Maintenance;
  schedule?: { id: string; type: MaintenanceType; title: string | null };
}>();
const emit = defineEmits<{ saved: []; close: [] }>();

const { record } = props;
const draft = reactive({
  type: record?.type ?? props.schedule?.type ?? 'ENGINE_OIL',
  title: record?.title ?? props.schedule?.title ?? null,
  description: record?.description ?? null,
  doneOn: record?.doneOn ?? (today() as string | null),
  mileageKm: record ? record.mileageKm : props.vehicle.mileageKm,
  provider: record?.provider ?? null,
  parts: record?.parts ?? null,
  partsCost: record?.partsCost ?? null,
  laborCost: record?.laborCost ?? null,
  totalCost: record?.totalCost ?? null,
  notes: record?.notes ?? null,
});
const files = ref(storedDrafts(record?.files ?? []));

type Maker = 'SELF' | 'PRO';
const maker = ref<Maker>(record && !record.selfMade ? 'PRO' : 'SELF');
const MAKERS: readonly { value: Maker; label: string }[] = [
  { value: 'SELF', label: t('garage.maintenance.selfMade') },
  { value: 'PRO', label: t('garage.maintenance.professional') },
];

const schedules = ref<Schedule[]>([]);
const scheduleId = ref<string | null>(props.schedule?.id ?? null);
const scheduleOptions = computed(() =>
  schedules.value.map((schedule) => ({
    value: schedule.id,
    label: maintenanceLabel(schedule.type, schedule.title),
  })),
);

function suggestSchedule(): void {
  scheduleId.value = schedules.value.find((s) => s.type === draft.type)?.id ?? null;
}

onMounted(async () => {
  if (record) return;
  try {
    const all = await garageApi.schedules(props.vehicle.id, today());
    schedules.value = all.filter((schedule) => schedule.type !== 'REMINDER');
    if (!props.schedule) suggestSchedule();
  } catch {
    // Sans la liste, l'entretien s'enregistre quand même, sans échéance proposée.
  }
});
watch(() => draft.type, suggestSchedule);

async function save(): Promise<void> {
  const payload: MaintenanceDraft = {
    ...draft,
    doneOn: draft.doneOn ?? today(),
    selfMade: maker.value === 'SELF',
    provider: maker.value === 'SELF' ? null : draft.provider,
    fileIds: await uploadDrafts(files.value),
  };
  if (record) await garageApi.updateMaintenance(record.id, payload);
  else await garageApi.createMaintenance(props.vehicle.id, payload, scheduleId.value ?? undefined);
}

const remove = record && {
  confirm: t('garage.confirmDeleteItem', { title: maintenanceLabel(record.type, record.title) }),
  run: () => garageApi.deleteMaintenance(record.id),
};
/** Rien de caché quand il y a déjà quelque chose à voir. */
const showDetails = Boolean(
  record && (record.parts ?? record.partsCost ?? record.laborCost ?? record.notes),
);
</script>

<template>
  <FormModal
    :title="record ? t('garage.maintenanceForm.edit') : t('garage.maintenanceForm.new')"
    :save="save"
    :remove="remove"
    @saved="emit('saved')"
    @close="emit('close')"
  >
    <div class="field-row">
      <SelectField
        v-model="draft.type"
        :label="t('garage.maintenanceForm.type')"
        :options="MAINTENANCE_TYPES"
      />
      <TextField
        v-model="draft.doneOn"
        type="date"
        required
        :max="today()"
        :label="t('garage.maintenanceForm.date')"
      />
    </div>
    <div v-if="scheduleOptions.length">
      <SelectField
        v-model="scheduleId"
        :label="t('garage.maintenanceForm.schedule')"
        :options="scheduleOptions"
        :empty="t('garage.maintenanceForm.noSchedule')"
      />
      <small v-if="scheduleId">{{ t('garage.maintenanceForm.scheduleHint') }}</small>
    </div>
    <TextField v-model="draft.title" :label="t('garage.maintenanceForm.title')" />
    <div class="field-row">
      <MileageField v-model="draft.mileageKm" :features="vehicle.features" />
      <NumberField
        v-model="draft.totalCost"
        :label="t('garage.maintenanceForm.total')"
        :placeholder="t('garage.maintenanceForm.totalHint')"
        :step="0.01"
        unit="€"
      />
    </div>
    <SegmentedControl v-model="maker" :options="MAKERS" />
    <TextField
      v-if="maker === 'PRO'"
      v-model="draft.provider"
      :label="t('garage.maintenanceForm.provider')"
    />
    <FileField v-model="files" :label="t('garage.maintenanceForm.files')" />
    <details class="more" :open="showDetails">
      <summary>{{ t('garage.maintenanceForm.moreDetails') }}</summary>
      <div class="more__fields">
        <div class="field-row">
          <NumberField
            v-model="draft.partsCost"
            :label="t('garage.maintenanceForm.partsCost')"
            :step="0.01"
            unit="€"
          />
          <NumberField
            v-model="draft.laborCost"
            :label="t('garage.maintenanceForm.labor')"
            :step="0.01"
            unit="€"
          />
        </div>
        <TextField v-model="draft.parts" multiline :label="t('garage.maintenanceForm.parts')" />
        <TextField
          v-model="draft.description"
          multiline
          :label="t('garage.maintenanceForm.description')"
        />
        <TextField v-model="draft.notes" multiline :label="t('garage.vehicleForm.notes')" />
      </div>
    </details>
  </FormModal>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.more summary {
  cursor: pointer;
  color: var(--color-text-secondary);
}

.more__fields {
  display: grid;
  gap: $space-14;
  margin-top: $space-14;
}
</style>
