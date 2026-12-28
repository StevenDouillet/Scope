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
  type Upgrade,
  type UpgradeDraft,
  type UpgradeStatus,
  type VehicleCard,
} from '@/services/api/garageApi';
import { normalizeUrl } from '@/utils/url';
import { today } from './garageDialogs';
import { PRIORITIES, UPGRADE_CATEGORIES, UPGRADE_COLUMNS } from './garageLabels';

/** Amélioration : simple idée, pièce à acheter ou projet complet. */
const props = defineProps<{
  vehicle: VehicleCard;
  upgrade?: Upgrade;
  status?: UpgradeStatus;
}>();
const emit = defineEmits<{ saved: []; close: [] }>();

const { upgrade } = props;
const draft = reactive({
  title: upgrade?.title ?? null,
  description: upgrade?.description ?? null,
  category: upgrade?.category ?? 'OTHER',
  priority: upgrade?.priority ?? 'MEDIUM',
  status: upgrade?.status ?? props.status ?? 'IDEA',
  estimatedCost: upgrade?.estimatedCost ?? null,
  actualCost: upgrade?.actualCost ?? null,
  supplier: upgrade?.supplier ?? null,
  partReference: upgrade?.partReference ?? null,
  productUrl: upgrade?.productUrl ?? null,
  notes: upgrade?.notes ?? null,
  doneOn: upgrade?.doneOn ?? null,
});
const files = ref(storedDrafts(upgrade?.files ?? []));

async function save(): Promise<void> {
  const payload: UpgradeDraft = {
    ...draft,
    title: draft.title ?? '',
    productUrl: draft.productUrl && normalizeUrl(draft.productUrl),
    doneOn: draft.status === 'DONE' ? (draft.doneOn ?? today()) : null,
    fileIds: await uploadDrafts(files.value),
  };
  if (upgrade) await garageApi.updateUpgrade(upgrade.id, payload);
  else await garageApi.createUpgrade(props.vehicle.id, payload);
}

const remove = upgrade && {
  confirm: t('garage.confirmDeleteItem', { title: upgrade.title }),
  run: () => garageApi.deleteUpgrade(upgrade.id),
};
</script>

<template>
  <FormModal
    :title="upgrade ? t('garage.upgradeForm.edit') : t('garage.upgradeForm.new')"
    :save="save"
    :remove="remove"
    @saved="emit('saved')"
    @close="emit('close')"
  >
    <TextField v-model="draft.title" required :label="t('garage.upgradeForm.title')" />
    <div class="field-row">
      <SelectField v-model="draft.status" :label="t('common.status')" :options="UPGRADE_COLUMNS" />
      <SelectField
        v-model="draft.category"
        :label="t('garage.upgradeForm.category')"
        :options="UPGRADE_CATEGORIES"
      />
      <SelectField
        v-model="draft.priority"
        :label="t('garage.upgradeForm.priority')"
        :options="PRIORITIES"
      />
    </div>
    <div class="field-row">
      <NumberField
        v-model="draft.estimatedCost"
        :label="t('garage.upgradeForm.estimated')"
        :step="0.01"
        unit="€"
      />
      <NumberField
        v-model="draft.actualCost"
        :label="t('garage.upgradeForm.actual')"
        :step="0.01"
        unit="€"
      />
      <TextField
        v-if="draft.status === 'DONE'"
        v-model="draft.doneOn"
        type="date"
        :label="t('garage.upgradeForm.doneOn')"
      />
    </div>
    <div class="field-row">
      <TextField v-model="draft.supplier" :label="t('garage.upgradeForm.supplier')" />
      <TextField v-model="draft.partReference" :label="t('garage.upgradeForm.part')" />
    </div>
    <TextField
      v-model="draft.productUrl"
      :label="t('garage.upgradeForm.link')"
      :maxlength="2000"
      placeholder="https://"
    />
    <TextField
      v-model="draft.description"
      multiline
      :label="t('garage.maintenanceForm.description')"
    />
    <TextField v-model="draft.notes" multiline :label="t('garage.vehicleForm.notes')" />
    <FileField v-model="files" :label="t('garage.upgradeForm.photos')" />
  </FormModal>
</template>
