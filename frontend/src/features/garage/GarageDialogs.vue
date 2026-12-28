<script setup lang="ts">
import { t } from '@/i18n';
import { useToastStore } from '@/stores/toast';
import DocumentDialog from './DocumentDialog.vue';
import ExpenseDialog from './ExpenseDialog.vue';
import type { GarageDialog } from './garageDialogs';
import MaintenanceDialog from './MaintenanceDialog.vue';
import MileageDialog from './MileageDialog.vue';
import ScheduleDialog from './ScheduleDialog.vue';
import UpgradeDialog from './UpgradeDialog.vue';
import VehicleDialog from './VehicleDialog.vue';

/** Affiche la fenêtre de saisie demandée par la page, une seule à la fois. */
const dialog = defineModel<GarageDialog | null>({ required: true });

const emit = defineEmits<{
  /** Quelque chose a changé : la page se recharge. */
  saved: [];
  created: [vehicleId: string];
}>();

const toast = useToastStore();

function close(): void {
  dialog.value = null;
}

function onSaved(): void {
  close();
  toast.notify(t('common.saved'));
  emit('saved');
}
</script>

<template>
  <VehicleDialog
    v-if="dialog?.kind === 'vehicle'"
    :details="dialog.details"
    @saved="onSaved"
    @created="emit('created', $event)"
    @close="close"
  />
  <MileageDialog
    v-else-if="dialog?.kind === 'mileage'"
    :vehicle="dialog.vehicle"
    @saved="onSaved"
    @close="close"
  />
  <MaintenanceDialog
    v-else-if="dialog?.kind === 'maintenance'"
    :vehicle="dialog.vehicle"
    :record="dialog.record"
    :schedule="dialog.schedule"
    @saved="onSaved"
    @close="close"
  />
  <ScheduleDialog
    v-else-if="dialog?.kind === 'schedule'"
    :vehicle="dialog.vehicle"
    :schedule="dialog.schedule"
    :reminder="dialog.reminder"
    @saved="onSaved"
    @close="close"
  />
  <DocumentDialog
    v-else-if="dialog?.kind === 'document'"
    :vehicle="dialog.vehicle"
    :document="dialog.document"
    :document-kind="dialog.documentKind"
    @saved="onSaved"
    @close="close"
  />
  <ExpenseDialog
    v-else-if="dialog?.kind === 'expense'"
    :vehicle="dialog.vehicle"
    :entry="dialog.entry"
    @saved="onSaved"
    @close="close"
  />
  <UpgradeDialog
    v-else-if="dialog?.kind === 'upgrade'"
    :vehicle="dialog.vehicle"
    :upgrade="dialog.upgrade"
    :status="dialog.status"
    @saved="onSaved"
    @close="close"
  />
</template>
