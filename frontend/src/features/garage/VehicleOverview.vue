<script setup lang="ts">
import { computed } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import { t } from '@/i18n';
import type { HistoryEvent, VehicleDetails } from '@/services/api/garageApi';
import { formatDate } from '@/utils/format';
import DueList from './DueList.vue';
import type { GarageDialog } from './garageDialogs';
import { featureLabel, kmText, LEVEL_ICONS, maintenanceLabel } from './garageLabels';
import HistoryPanel from './HistoryPanel.vue';

/** Premier onglet de la fiche : ce qui arrive, l'administratif, les consommables, le récent. */
const props = defineProps<{ details: VehicleDetails; revision: number }>();
const emit = defineEmits<{
  open: [dialog: GarageDialog];
  openEvent: [event: HistoryEvent];
  changed: [];
  history: [];
}>();

const vehicle = computed(() => props.details.card);

const paperworkText = (item: VehicleDetails['paperwork'][number]): string => {
  if (item.expiresOn) return t('garage.paperwork.on', { date: formatDate(item.expiresOn) });
  return item.documentId ? t('garage.paperwork.provided') : t('garage.paperwork.missing');
};
</script>

<template>
  <div class="overview">
    <AppCard :title="t('garage.due.title')">
      <DueList
        :items="details.dueItems"
        :vehicle="vehicle"
        @open="emit('open', $event)"
        @changed="emit('changed')"
      />
    </AppCard>
    <div class="overview__side">
      <AppCard v-if="details.paperwork.length" :title="t('garage.paperwork.title')">
        <div v-for="item in details.paperwork" :key="item.feature" class="line">
          <span>{{ featureLabel(item.feature) }}</span>
          <small
            >{{ item.level ? `${LEVEL_ICONS[item.level]} ` : '' }}{{ paperworkText(item) }}</small
          >
        </div>
      </AppCard>
      <AppCard
        v-if="vehicle.features.includes('CONSUMABLES')"
        :title="t('garage.consumables.title')"
      >
        <div v-for="item in details.consumables" :key="item.type" class="line">
          <span>{{ maintenanceLabel(item.type) }}</span>
          <small>{{
            [
              formatDate(item.lastOn),
              item.sinceKm !== null &&
                t('garage.consumables.since', { since: kmText(item.sinceKm) }),
            ]
              .filter(Boolean)
              .join(' · ')
          }}</small>
        </div>
        <p v-if="!details.consumables.length" class="empty">{{ t('garage.consumables.empty') }}</p>
      </AppCard>
    </div>
    <HistoryPanel
      class="overview__history"
      :vehicle="vehicle"
      :revision="revision"
      :limit="5"
      @open="emit('openEvent', $event)"
      @all="emit('history')"
    />
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.overview {
  display: grid;
  grid-template-columns: 1.4fr 1fr;
  align-items: start;
  gap: $space-16;

  @include below($breakpoint-split) {
    grid-template-columns: minmax(0, 1fr);
  }
}

.overview__side {
  display: grid;
  gap: $space-16;
}

.overview__history {
  grid-column: 1 / -1;
}
</style>
