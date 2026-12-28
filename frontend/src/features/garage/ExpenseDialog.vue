<script setup lang="ts">
import { reactive } from 'vue';
import FormModal from '@/components/form/FormModal.vue';
import NumberField from '@/components/form/NumberField.vue';
import SelectField from '@/components/form/SelectField.vue';
import TextField from '@/components/form/TextField.vue';
import { t } from '@/i18n';
import { garageApi, type LedgerEntry, type VehicleCard } from '@/services/api/garageApi';
import { today } from './garageDialogs';
import { EXPENSE_CATEGORIES } from './garageLabels';

/** Dépense saisie à la main : assurance, contrôle technique, accessoire… */
const props = defineProps<{ vehicle: VehicleCard; entry?: LedgerEntry }>();
const emit = defineEmits<{ saved: []; close: [] }>();

const { entry } = props;
const draft = reactive({
  category: entry?.category ?? 'INSURANCE',
  title: entry?.title ?? null,
  amount: entry?.amount ?? null,
  spentOn: entry?.spentOn ?? (today() as string | null),
  supplier: entry?.supplier ?? null,
  notes: entry?.notes ?? null,
});

async function save(): Promise<void> {
  const payload = {
    ...draft,
    title: draft.title ?? '',
    amount: draft.amount ?? 0,
    spentOn: draft.spentOn ?? today(),
  };
  if (entry) await garageApi.updateExpense(entry.id, payload);
  else await garageApi.createExpense(props.vehicle.id, payload);
}

const remove = entry && {
  confirm: t('garage.confirmDeleteItem', { title: entry.title ?? '' }),
  run: () => garageApi.deleteExpense(entry.id),
};
</script>

<template>
  <FormModal
    :title="entry ? t('garage.expenseForm.edit') : t('garage.expenseForm.new')"
    :save="save"
    :remove="remove"
    @saved="emit('saved')"
    @close="emit('close')"
  >
    <TextField v-model="draft.title" required :label="t('garage.expenseForm.title')" />
    <div class="field-row">
      <SelectField
        v-model="draft.category"
        :label="t('garage.expenseForm.category')"
        :options="EXPENSE_CATEGORIES"
      />
      <NumberField
        v-model="draft.amount"
        required
        :label="t('garage.expenseForm.amount')"
        :step="0.01"
        unit="€"
      />
    </div>
    <div class="field-row">
      <TextField
        v-model="draft.spentOn"
        type="date"
        required
        :label="t('garage.expenseForm.date')"
      />
      <TextField v-model="draft.supplier" :label="t('garage.expenseForm.supplier')" />
    </div>
    <TextField v-model="draft.notes" multiline :label="t('garage.vehicleForm.notes')" />
    <small v-if="!entry">{{ t('garage.expenseForm.hint') }}</small>
  </FormModal>
</template>
