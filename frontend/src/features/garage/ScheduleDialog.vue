<script setup lang="ts">
import { reactive, ref } from 'vue';
import FormModal from '@/components/form/FormModal.vue';
import NumberField from '@/components/form/NumberField.vue';
import SelectField from '@/components/form/SelectField.vue';
import TextField from '@/components/form/TextField.vue';
import SegmentedControl from '@/components/ui/SegmentedControl.vue';
import { t } from '@/i18n';
import { ApiError } from '@/services/api/apiError';
import {
  garageApi,
  type Schedule,
  type ScheduleDraft,
  type VehicleCard,
} from '@/services/api/garageApi';
import { maintenanceLabel, SCHEDULE_TYPES } from './garageLabels';
import MileageField from './MileageField.vue';

/** Planifie un entretien ou un rappel : une seule fois, ou selon une périodicité. */
const props = defineProps<{
  vehicle: VehicleCard;
  schedule?: Schedule;
  /** Rappel simple plutôt qu'entretien. */
  reminder?: boolean;
}>();
const emit = defineEmits<{ saved: []; close: [] }>();

const { schedule } = props;
const draft = reactive({
  type: schedule?.type ?? (props.reminder ? 'REMINDER' : 'ENGINE_OIL'),
  title: schedule?.title ?? null,
  description: schedule?.description ?? null,
  intervalMonths: schedule?.intervalMonths ?? null,
  intervalKm: schedule?.intervalKm ?? null,
  lastOn: schedule?.lastOn ?? null,
  lastKm: schedule?.lastKm ?? null,
  dueOn: schedule?.dueOn ?? null,
  dueKm: schedule?.dueKm ?? null,
  leadDays: schedule?.leadDays ?? null,
  leadKm: schedule?.leadKm ?? null,
});

type Mode = 'REPEAT' | 'ONCE';
const mode = ref<Mode>(
  schedule ? (schedule.recurring ? 'REPEAT' : 'ONCE') : props.reminder ? 'ONCE' : 'REPEAT',
);
const MODES: readonly { value: Mode; label: string }[] = [
  { value: 'REPEAT', label: t('garage.scheduleForm.repeat') },
  { value: 'ONCE', label: t('garage.scheduleForm.once') },
];
/** Anticipation appliquée par le serveur quand le champ est vide. */
const DEFAULT_LEAD_KM = '1000';

async function save(): Promise<void> {
  const repeat = mode.value === 'REPEAT';
  const complete = repeat
    ? draft.intervalMonths !== null || draft.intervalKm !== null
    : draft.dueOn !== null || draft.dueKm !== null;
  if (!complete) {
    const detail = t('garage.scheduleForm.required');
    throw new ApiError({ status: 400, title: detail });
  }
  const payload: ScheduleDraft = {
    ...draft,
    intervalMonths: repeat ? draft.intervalMonths : null,
    intervalKm: repeat ? draft.intervalKm : null,
    lastOn: repeat ? draft.lastOn : null,
    lastKm: repeat ? draft.lastKm : null,
    dueOn: repeat ? null : draft.dueOn,
    dueKm: repeat ? null : draft.dueKm,
  };
  if (schedule) await garageApi.updateSchedule(schedule.id, payload);
  else await garageApi.createSchedule(props.vehicle.id, payload);
}

const remove = schedule && {
  confirm: t('garage.confirmDeleteItem', {
    title: maintenanceLabel(schedule.type, schedule.title),
  }),
  run: () => garageApi.deleteSchedule(schedule.id),
};
const heading = schedule
  ? t('garage.scheduleForm.edit')
  : props.reminder
    ? t('garage.scheduleForm.newReminder')
    : t('garage.scheduleForm.new');
</script>

<template>
  <FormModal
    :title="heading"
    :save="save"
    :remove="remove"
    @saved="emit('saved')"
    @close="emit('close')"
  >
    <SelectField
      v-model="draft.type"
      :label="t('garage.scheduleForm.type')"
      :options="SCHEDULE_TYPES"
    />
    <TextField v-model="draft.title" :label="t('garage.maintenanceForm.title')" />
    <SegmentedControl v-model="mode" :options="MODES" />

    <fieldset class="field-group">
      <legend>{{ t('garage.scheduleForm.criteria') }}</legend>
      <div v-if="mode === 'REPEAT'" class="field-row">
        <NumberField
          v-model="draft.intervalMonths"
          :label="t('garage.scheduleForm.intervalMonths')"
          :min="1"
          :max="600"
        />
        <MileageField
          v-model="draft.intervalKm"
          :features="vehicle.features"
          :label="t('garage.scheduleForm.intervalKm')"
        />
      </div>
      <div v-else class="field-row">
        <TextField v-model="draft.dueOn" type="date" :label="t('garage.scheduleForm.dueDate')" />
        <MileageField v-model="draft.dueKm" :features="vehicle.features" />
      </div>
    </fieldset>

    <fieldset v-if="mode === 'REPEAT'" class="field-group">
      <legend>{{ t('garage.scheduleForm.last') }}</legend>
      <div class="field-row">
        <TextField v-model="draft.lastOn" type="date" :label="t('garage.scheduleForm.lastOn')" />
        <MileageField v-model="draft.lastKm" :features="vehicle.features" />
      </div>
      <small>{{ t('garage.scheduleForm.lastHint') }}</small>
    </fieldset>

    <fieldset class="field-group">
      <legend>{{ t('garage.scheduleForm.lead') }}</legend>
      <div class="field-row">
        <NumberField
          v-model="draft.leadDays"
          :label="t('garage.scheduleForm.leadDays')"
          :unit="t('garage.scheduleForm.unitDays')"
          placeholder="30"
        />
        <MileageField
          v-model="draft.leadKm"
          :features="vehicle.features"
          :placeholder="DEFAULT_LEAD_KM"
        />
      </div>
    </fieldset>
    <TextField v-model="draft.description" multiline :label="t('garage.vehicleForm.notes')" />
  </FormModal>
</template>
