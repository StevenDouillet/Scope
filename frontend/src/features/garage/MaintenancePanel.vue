<script setup lang="ts">
import { computed } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import FileList from '@/features/files/FileList.vue';
import { t } from '@/i18n';
import {
  garageApi,
  type DueItem,
  type Maintenance,
  type Schedule,
  type VehicleCard,
} from '@/services/api/garageApi';
import { useToastStore } from '@/stores/toast';
import { formatDate, formatMoney } from '@/utils/format';
import DueList from './DueList.vue';
import { today, type GarageDialog } from './garageDialogs';
import { kmText, maintenanceLabel } from './garageLabels';
import { usePanelData } from '@/composables/usePanelData';

/** Échéances et entretiens réalisés d'un véhicule. */
const props = defineProps<{ vehicle: VehicleCard; revision: number }>();
const emit = defineEmits<{ open: [dialog: GarageDialog]; changed: [] }>();

const toast = useToastStore();
const { data, failed } = usePanelData(
  async () => {
    const [schedules, records] = await Promise.all([
      garageApi.schedules(props.vehicle.id, today()),
      garageApi.maintenance(props.vehicle.id),
    ]);
    return { schedules, records };
  },
  () => [props.revision, props.vehicle.id],
);

const watched = computed<DueItem[]>(() =>
  (data.value?.schedules ?? []).flatMap((schedule) => (schedule.state ? [schedule.state] : [])),
);
/** Désactivées, ou dont le critère n'est plus suivi sur ce véhicule. */
const unwatched = computed(() =>
  (data.value?.schedules ?? []).filter((schedule) => !schedule.state),
);

const intervalText = (schedule: Schedule): string => {
  const parts = [
    ...(schedule.intervalKm === null ? [] : [kmText(schedule.intervalKm)]),
    ...(schedule.intervalMonths === null
      ? []
      : [t('garage.maintenance.months', { count: schedule.intervalMonths })]),
  ];
  return parts.length
    ? t('garage.maintenance.every', { interval: parts.join(` ${t('garage.due.or')} `) })
    : '';
};

async function enable(schedule: Schedule): Promise<void> {
  try {
    await garageApi.setScheduleActive(schedule.id, true);
    emit('changed');
  } catch {
    toast.notify(t('common.saveError'));
  }
}

const detailsOf = (record: Maintenance): string =>
  [
    formatDate(record.doneOn),
    kmText(record.mileageKm),
    record.selfMade
      ? t('garage.maintenance.selfMade')
      : (record.provider ?? t('garage.maintenance.professional')),
  ]
    .filter(Boolean)
    .join(' · ');
</script>

<template>
  <div v-if="failed" class="box empty" role="alert">{{ t('garage.loadError') }}</div>
  <div v-else-if="data" class="maintenance">
    <AppCard :title="t('garage.maintenance.planned')">
      <DueList
        v-if="watched.length"
        :items="watched"
        :vehicle="vehicle"
        @open="emit('open', $event)"
        @changed="emit('changed')"
      />
      <div v-for="schedule in unwatched" :key="schedule.id" class="line">
        <button
          type="button"
          class="maintenance__open"
          @click="emit('open', { kind: 'schedule', vehicle, schedule })"
        >
          <b>{{ maintenanceLabel(schedule.type, schedule.title) }}</b>
          <small>{{
            [t('garage.maintenance.off'), intervalText(schedule)].filter(Boolean).join(' · ')
          }}</small>
        </button>
        <button v-if="!schedule.active" type="button" @click="enable(schedule)">
          {{ t('garage.maintenance.enable') }}
        </button>
      </div>
      <p v-if="!data.schedules.length" class="empty">{{ t('garage.maintenance.plannedEmpty') }}</p>
    </AppCard>

    <AppCard :title="t('garage.maintenance.done')">
      <div v-for="record in data.records" :key="record.id" class="maintenance__record">
        <div class="maintenance__head">
          <button
            type="button"
            class="maintenance__open"
            @click="emit('open', { kind: 'maintenance', vehicle, record })"
          >
            <b>{{ maintenanceLabel(record.type, record.title) }}</b>
            <small>{{ detailsOf(record) }}</small>
          </button>
          <b v-if="record.totalCost !== null" class="tabular">{{
            formatMoney(record.totalCost)
          }}</b>
        </div>
        <small v-if="record.parts" class="maintenance__parts">{{ record.parts }}</small>
        <FileList :files="record.files" />
      </div>
      <p v-if="!data.records.length" class="empty">{{ t('garage.maintenance.doneEmpty') }}</p>
    </AppCard>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.maintenance {
  display: grid;
  grid-template-columns: 1fr 1.3fr;
  align-items: start;
  gap: $space-16;

  @include below($breakpoint-split) {
    grid-template-columns: minmax(0, 1fr);
  }
}

.maintenance__record {
  display: grid;
  gap: $space-8;
  padding: $space-12 0;
  border-bottom: $border-width solid var(--color-border);

  &:last-child {
    padding-bottom: 0;
    border-bottom: 0;
  }
}

.maintenance__head {
  display: flex;
  justify-content: space-between;
  gap: $space-12;
}

.maintenance__open {
  display: grid;
  flex: 1;
  gap: $space-2;
  min-width: 0;
  padding: 0;
  text-align: left;
  background: none;
  border: 0;

  &:hover b {
    color: var(--color-primary-light);
  }
}

.maintenance__parts {
  white-space: pre-line;
}
</style>
