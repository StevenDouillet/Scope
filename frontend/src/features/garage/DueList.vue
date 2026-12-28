<script setup lang="ts">
import { ref } from 'vue';
import { t } from '@/i18n';
import {
  garageApi,
  type DocumentKind,
  type DueItem,
  type MaintenanceType,
  type VehicleCard,
} from '@/services/api/garageApi';
import { useToastStore } from '@/stores/toast';
import { localIsoDate } from '@/utils/date';
import { formatDate } from '@/utils/format';
import { dialogFor, today, type GarageDialog } from './garageDialogs';
import { dueLabel, dueText, LEVEL_ICONS } from './garageLabels';

/**
 * Échéances, de la plus urgente à la plus lointaine. Un clic sur une ligne ouvre ses actions :
 * terminer, reporter, modifier, désactiver, voir le véhicule.
 */
const props = defineProps<{
  items: readonly DueItem[];
  /** Véhicule de la page, qui n'est alors pas répété sur chaque ligne. */
  vehicle?: VehicleCard;
}>();

const emit = defineEmits<{
  open: [dialog: GarageDialog];
  changed: [];
}>();

const SNOOZE_DAYS = [7, 30];

const toast = useToastStore();
const expanded = ref<string | null>(null);

function toggle(id: string): void {
  expanded.value = expanded.value === id ? null : id;
}

/** Exécute une action et prévient la page ; un échec affiche un message. */
async function run(action: () => Promise<unknown>, message?: string): Promise<void> {
  try {
    await action();
    expanded.value = null;
    if (message) toast.notify(message);
    emit('changed');
  } catch {
    toast.notify(t('common.saveError'));
  }
}

async function openDialog(prepare: () => Promise<GarageDialog | null>): Promise<void> {
  try {
    const dialog = await prepare();
    if (dialog) emit('open', dialog);
  } catch {
    toast.notify(t('garage.loadError'));
  }
}

const vehicleOf = async (item: DueItem): Promise<VehicleCard> =>
  props.vehicle ?? (await garageApi.vehicle(item.vehicleId, today())).card;

/** Un rappel se termine d'un clic ; un entretien ou un document renouvelé se saisit. */
function complete(item: DueItem): void {
  if (item.source === 'SCHEDULE' && item.kind === 'REMINDER') {
    void run(() => garageApi.completeSchedule(item.id, today()), t('garage.due.doneToast'));
    return;
  }
  void openDialog(async () => {
    const vehicle = await vehicleOf(item);
    return item.source === 'DOCUMENT'
      ? { kind: 'document', vehicle, documentKind: item.kind as DocumentKind }
      : {
          kind: 'maintenance',
          vehicle,
          schedule: { id: item.id, type: item.kind as MaintenanceType, title: item.title },
        };
  });
}

function edit(item: DueItem): void {
  void openDialog(async () =>
    dialogFor(await vehicleOf(item), item.source === 'DOCUMENT' ? 'document' : 'schedule', item.id),
  );
}

function snooze(item: DueItem, days: number | null): void {
  let until: string | null = null;
  if (days !== null) {
    const date = new Date();
    date.setDate(date.getDate() + days);
    until = localIsoDate(date);
  }
  void run(
    () =>
      item.source === 'DOCUMENT'
        ? garageApi.snoozeDocument(item.id, until)
        : garageApi.snoozeSchedule(item.id, until),
    until ? t('garage.due.snoozed', { date: formatDate(until) }) : undefined,
  );
}

function disable(item: DueItem): void {
  void run(async () => {
    if (item.source === 'SCHEDULE') return garageApi.setScheduleActive(item.id, false);
    const documents = await garageApi.documents(item.vehicleId, today());
    const document = documents.find((candidate) => candidate.id === item.id);
    if (!document) return undefined;
    const { files, ...draft } = document;
    return garageApi.updateDocument(item.id, {
      ...draft,
      reminderDays: null,
      fileIds: files.map((file) => file.id),
    });
  }, t('garage.due.disabled'));
}
</script>

<template>
  <ul v-if="items.length" class="due">
    <li v-for="item in items" :key="item.id" class="due__item">
      <button
        type="button"
        class="due__summary"
        :aria-expanded="expanded === item.id"
        @click="toggle(item.id)"
      >
        <span class="due__icon">{{ LEVEL_ICONS[item.level] }}</span>
        <span class="due__text">
          <b
            ><template v-if="!vehicle">{{ item.vehicleName }} — </template>{{ dueLabel(item) }}</b
          >
          <small :class="{ due__late: item.level === 'OVERDUE' }">{{ dueText(item) }}</small>
          <small v-if="item.snoozedUntil">{{
            t('garage.due.snoozed', { date: formatDate(item.snoozedUntil) })
          }}</small>
        </span>
        <span class="due__chevron" aria-hidden="true">{{ expanded === item.id ? '▴' : '▾' }}</span>
      </button>
      <div v-if="expanded === item.id" class="due__actions">
        <button type="button" class="primary" @click="complete(item)">
          {{ item.source === 'DOCUMENT' ? t('garage.due.renew') : t('garage.due.done') }}
        </button>
        <button v-if="item.snoozedUntil" type="button" @click="snooze(item, null)">
          {{ t('garage.due.unsnooze') }}
        </button>
        <template v-else>
          <button v-for="days in SNOOZE_DAYS" :key="days" type="button" @click="snooze(item, days)">
            {{ t('garage.due.snooze', { days }) }}
          </button>
        </template>
        <button type="button" @click="edit(item)">{{ t('garage.due.edit') }}</button>
        <button type="button" @click="disable(item)">{{ t('garage.due.disable') }}</button>
        <button
          v-if="!vehicle"
          type="button"
          @click="$router.push({ name: 'vehicle', params: { id: item.vehicleId } })"
        >
          {{ t('garage.due.see') }}
        </button>
      </div>
    </li>
  </ul>
  <p v-else class="empty">{{ t('garage.due.empty') }}</p>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.due {
  display: grid;
  gap: $space-8;
  margin: 0;
  padding: 0;
  list-style: none;
}

.due__item {
  background: var(--input-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-md;

  &:hover {
    border-color: var(--color-border-stronger);
  }
}

.due__summary {
  display: flex;
  align-items: center;
  gap: $space-10;
  width: 100%;
  padding: $space-10 $space-12;
  text-align: left;
  background: none;
  border: 0;
}

.due__icon {
  font-size: $font-size-12;
}

.due__text {
  display: grid;
  flex: 1;
  gap: $space-2;
  min-width: 0;

  b {
    font-weight: $font-weight-semibold;
  }
}

.due__late {
  color: var(--color-danger-text);
}

.due__chevron {
  color: var(--color-text-muted);
}

.due__actions {
  display: flex;
  flex-wrap: wrap;
  gap: $space-6;
  padding: 0 $space-12 $space-12;

  button {
    padding: $space-6 $space-10;
    font-size: $font-size-12;
  }
}

@include touch {
  .due__actions button {
    min-height: $touch-target-size;
  }
}
</style>
