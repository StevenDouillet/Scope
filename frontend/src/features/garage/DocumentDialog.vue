<script setup lang="ts">
import { reactive, ref } from 'vue';
import FormModal from '@/components/form/FormModal.vue';
import NumberField from '@/components/form/NumberField.vue';
import SelectField from '@/components/form/SelectField.vue';
import TextField from '@/components/form/TextField.vue';
import { storedDrafts, uploadDrafts } from '@/features/files/fileDraft';
import FileField from '@/features/files/FileField.vue';
import { t } from '@/i18n';
import {
  garageApi,
  type DocumentDraft,
  type DocumentKind,
  type VehicleCard,
  type VehicleDocument,
} from '@/services/api/garageApi';
import { DOCUMENT_KINDS, documentLabel } from './garageLabels';

/** Rappel proposé avant l'expiration d'un document. */
const DEFAULT_REMINDER_DAYS = 30;

const props = defineProps<{
  vehicle: VehicleCard;
  document?: VehicleDocument;
  documentKind?: DocumentKind;
}>();
const emit = defineEmits<{ saved: []; close: [] }>();

const { document } = props;
const draft = reactive({
  kind: document?.kind ?? props.documentKind ?? 'REGISTRATION',
  title: document?.title ?? null,
  description: document?.description ?? null,
  issuedOn: document?.issuedOn ?? null,
  expiresOn: document?.expiresOn ?? null,
});
const remind = ref(document ? document.reminderDays !== null : true);
const reminderDays = ref<number | null>(document?.reminderDays ?? DEFAULT_REMINDER_DAYS);
const files = ref(storedDrafts(document?.files ?? []));

async function save(): Promise<void> {
  const payload: DocumentDraft = {
    ...draft,
    reminderDays:
      draft.expiresOn && remind.value ? (reminderDays.value ?? DEFAULT_REMINDER_DAYS) : null,
    fileIds: await uploadDrafts(files.value),
  };
  if (document) await garageApi.updateDocument(document.id, payload);
  else await garageApi.createDocument(props.vehicle.id, payload);
}

const remove = document && {
  confirm: t('garage.confirmDeleteItem', { title: documentLabel(document.kind, document.title) }),
  run: () => garageApi.deleteDocument(document.id),
};
</script>

<template>
  <FormModal
    :title="document ? t('garage.documentForm.edit') : t('garage.documentForm.new')"
    :save="save"
    :remove="remove"
    @saved="emit('saved')"
    @close="emit('close')"
  >
    <SelectField
      v-model="draft.kind"
      :label="t('garage.documentForm.kind')"
      :options="DOCUMENT_KINDS"
    />
    <TextField v-model="draft.title" :label="t('garage.maintenanceForm.title')" />
    <FileField v-model="files" :label="t('garage.documentForm.files')" />
    <div class="field-row">
      <TextField v-model="draft.issuedOn" type="date" :label="t('garage.documentForm.issuedOn')" />
      <TextField
        v-model="draft.expiresOn"
        type="date"
        :label="t('garage.documentForm.expiresOn')"
      />
    </div>
    <template v-if="draft.expiresOn">
      <label class="check">
        <input v-model="remind" type="checkbox" />{{ t('garage.documentForm.remind') }}
      </label>
      <NumberField
        v-if="remind"
        v-model="reminderDays"
        :label="t('garage.documentForm.reminderDays')"
        :max="3650"
        :unit="t('garage.scheduleForm.unitDays')"
      />
    </template>
    <TextField
      v-model="draft.description"
      multiline
      :label="t('garage.maintenanceForm.description')"
    />
  </FormModal>
</template>
