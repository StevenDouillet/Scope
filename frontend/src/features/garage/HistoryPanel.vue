<script setup lang="ts">
import { computed, ref } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import SegmentedControl from '@/components/ui/SegmentedControl.vue';
import { t } from '@/i18n';
import {
  garageApi,
  type DocumentKind,
  type HistoryEvent,
  type HistoryType,
  type MaintenanceType,
  type VehicleCard,
} from '@/services/api/garageApi';
import { formatDate, formatMoney } from '@/utils/format';
import {
  documentLabel,
  HISTORY_ICONS,
  HISTORY_TYPES,
  historyLabel,
  maintenanceLabel,
  kmText,
} from './garageLabels';
import { usePanelData } from '@/composables/usePanelData';

/** Chronologie d'un véhicule ; chaque événement ouvre l'élément d'où il vient. */
const props = defineProps<{
  vehicle: VehicleCard;
  revision: number;
  /** Seulement les derniers événements, sans filtre (vue d'ensemble). */
  limit?: number;
}>();
const emit = defineEmits<{ open: [event: HistoryEvent]; all: [] }>();

const filter = ref<HistoryType | 'ALL'>('ALL');
const filters = computed(() => [
  { value: 'ALL' as const, label: t('garage.history.all') },
  ...HISTORY_TYPES,
]);

const { data, failed } = usePanelData(
  () => garageApi.history(props.vehicle.id, filter.value === 'ALL' ? undefined : filter.value),
  () => [props.revision, props.vehicle.id, filter.value],
);
const events = computed(() => data.value?.slice(0, props.limit));

function labelOf(event: HistoryEvent): string {
  switch (event.type) {
    case 'MAINTENANCE':
    case 'REPAIR':
      return maintenanceLabel(event.kind as MaintenanceType, event.title);
    case 'DOCUMENT':
      return documentLabel(event.kind as DocumentKind, event.title);
    default:
      return event.title ?? historyLabel(event.type);
  }
}
</script>

<template>
  <div v-if="failed" class="box empty" role="alert">{{ t('garage.loadError') }}</div>
  <AppCard v-else-if="events" :title="limit ? t('garage.history.title') : t('garage.tabs.history')">
    <template v-if="limit" #actions>
      <button type="button" @click="emit('all')">{{ t('garage.history.see') }} →</button>
    </template>
    <SegmentedControl v-if="!limit" v-model="filter" :options="filters" class="history__filter" />
    <ol v-if="events.length" class="history">
      <li v-for="event in events" :key="event.type + event.id">
        <span class="history__icon" aria-hidden="true">{{ HISTORY_ICONS[event.type] }}</span>
        <button type="button" class="history__event" @click="emit('open', event)">
          <span class="history__text">
            <b>{{ labelOf(event) }}</b>
            <small>{{
              [
                formatDate(event.date),
                labelOf(event) === historyLabel(event.type) ? null : historyLabel(event.type),
                kmText(event.mileageKm),
                event.detail,
              ]
                .filter(Boolean)
                .join(' · ')
            }}</small>
          </span>
          <b v-if="event.amount !== null" class="tabular">{{ formatMoney(event.amount) }}</b>
        </button>
      </li>
    </ol>
    <p v-else class="empty">{{ t('garage.history.empty') }}</p>
  </AppCard>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

$icon-size: 30px;

.history__filter {
  margin-bottom: $space-18;
}

.history {
  margin: 0;
  padding: 0;
  list-style: none;

  li {
    position: relative;
    display: flex;
    gap: $space-12;
    padding-bottom: $space-16;

    // Fil de la chronologie, jusqu'à l'événement suivant.
    &:not(:last-child)::before {
      content: '';
      position: absolute;
      top: $icon-size;
      bottom: 0;
      left: calc($icon-size / 2);
      width: $border-width;
      background: var(--color-border-strong);
    }

    &:last-child {
      padding-bottom: 0;
    }
  }
}

.history__icon {
  display: grid;
  flex-shrink: 0;
  place-items: center;
  width: $icon-size;
  height: $icon-size;
  font-size: $font-size-13;
  background: var(--input-background);
  border: $border-width solid var(--color-border-strong);
  border-radius: $radius-round;
}

.history__event {
  display: flex;
  flex: 1;
  justify-content: space-between;
  gap: $space-12;
  min-width: 0;
  padding: $space-4 0;
  text-align: left;
  background: none;
  border: 0;

  &:hover .history__text b {
    color: var(--color-primary-light);
  }
}

.history__text {
  display: grid;
  gap: $space-2;
  min-width: 0;
}
</style>
