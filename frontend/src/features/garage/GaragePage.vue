<script setup lang="ts">
import { computed, ref } from 'vue';
import { useRouter } from 'vue-router';
import PageHeader from '@/components/layout/PageHeader.vue';
import AppCard from '@/components/ui/AppCard.vue';
import MetricCards from '@/components/ui/MetricCards.vue';
import PageSkeleton from '@/components/ui/PageSkeleton.vue';
import { useFreshData } from '@/composables/useFreshData';
import { t } from '@/i18n';
import { garageApi, type GarageSummary, type VehicleCard } from '@/services/api/garageApi';
import { useCountersStore } from '@/stores/counters';
import DueList from './DueList.vue';
import { today, type GarageDialog } from './garageDialogs';
import GarageDialogs from './GarageDialogs.vue';
import VehicleTile from './VehicleTile.vue';

/** Page principale du garage : les voitures d'abord, puis ce qui demande une action. */

const router = useRouter();
const counters = useCountersStore();

const summary = ref<GarageSummary | null>(null);
/** Tous les véhicules, y compris vendus et archivés, dans l'ordre donné par le serveur. */
const vehicles = ref<VehicleCard[]>([]);
const loadError = ref(false);
const dialog = ref<GarageDialog | null>(null);

async function load(): Promise<void> {
  try {
    [summary.value, vehicles.value] = await Promise.all([
      garageApi.summary(today()),
      garageApi.vehicles(today()),
    ]);
    counters.garageOverdue = summary.value.overdue;
    counters.garageDueSoon = summary.value.dueSoon;
    loadError.value = false;
  } catch {
    loadError.value = true;
  }
}
useFreshData(load);

const metrics = computed(() => {
  const s = summary.value;
  if (!s) return [];
  return [
    {
      label: t('garage.metrics.vehicles'),
      value: s.vehicleCount,
      detail: t('garage.metrics.vehiclesDetail'),
    },
    {
      label: t('garage.metrics.dueSoon'),
      value: s.dueSoon,
      detail: t('garage.metrics.dueSoonDetail'),
      tone: s.dueSoon ? ('warn' as const) : undefined,
    },
    {
      label: t('garage.metrics.overdue'),
      value: s.overdue,
      detail: s.overdue ? t('garage.metrics.overdueDetail') : t('garage.metrics.overdueNone'),
      tone: s.overdue ? ('danger' as const) : undefined,
    },
  ];
});

/** Un véhicule ajouté s'ouvre sur sa fiche. */
function onCreated(id: string): void {
  void router.push({ name: 'vehicle', params: { id } });
}
</script>

<template>
  <PageHeader :title="t('garage.back')" :description="t('garage.description')">
    <template #actions>
      <button type="button" class="primary" @click="dialog = { kind: 'vehicle' }">
        ＋ {{ t('garage.addVehicle') }}
      </button>
    </template>
  </PageHeader>

  <div v-if="loadError" class="box empty" role="alert">{{ t('garage.loadError') }}</div>
  <template v-else-if="summary">
    <div class="garage">
      <MetricCards v-if="vehicles.length" :metrics="metrics" />
      <div v-if="vehicles.length" class="garage__main">
        <div class="garage__grid">
          <VehicleTile v-for="vehicle in vehicles" :key="vehicle.id" :vehicle="vehicle" />
        </div>
        <AppCard :title="t('garage.due.title')">
          <DueList :items="summary.nextDue" @open="dialog = $event" @changed="load" />
        </AppCard>
      </div>
      <p v-else class="box empty">{{ t('garage.empty') }}</p>
    </div>
  </template>
  <PageSkeleton v-else variant="tiles" />

  <GarageDialogs v-model="dialog" @saved="load" @created="onCreated" />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.garage {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: $space-18;
}

// Les voitures d'abord ; les échéances à côté si la place le permet, sinon dessous.
.garage__main {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  align-items: start;
  gap: $space-18;

  @include below($breakpoint-split) {
    grid-template-columns: minmax(0, 1fr);
  }
}

.garage__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(340px, 100%), 1fr));
  gap: $space-16;
}
</style>
