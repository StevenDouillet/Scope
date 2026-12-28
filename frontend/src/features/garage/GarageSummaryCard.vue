<script setup lang="ts">
import { computed, ref } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import { useFreshData } from '@/composables/useFreshData';
import { t } from '@/i18n';
import { garageApi, type GarageSummary } from '@/services/api/garageApi';
import { useCountersStore } from '@/stores/counters';
import { today, type GarageDialog } from './garageDialogs';
import DueList from './DueList.vue';
import GarageDialogs from './GarageDialogs.vue';

/** Alertes du garage sur la vue d'ensemble : elles se traitent sans changer de page. */

const MAX_ALERTS = 4;

const counters = useCountersStore();
const summary = ref<GarageSummary | null>(null);
const dialog = ref<GarageDialog | null>(null);
const alerts = computed(() =>
  (summary.value?.nextDue ?? []).filter((item) => item.level !== 'OK').slice(0, MAX_ALERTS),
);

async function load(): Promise<void> {
  try {
    summary.value = await garageApi.summary(today());
    counters.garageOverdue = summary.value.overdue;
    counters.garageDueSoon = summary.value.dueSoon;
  } catch {
    // La carte garde son dernier état connu ; le reste de la page n'en dépend pas.
  }
}

useFreshData(load);
</script>

<template>
  <AppCard
    v-if="summary"
    :title="t('garage.back')"
    :subtitle="t('garage.card.subtitle', { overdue: summary.overdue, soon: summary.dueSoon })"
  >
    <template #actions>
      <button type="button" @click="$router.push({ name: 'garage' })">
        {{ t('garage.card.all') }} →
      </button>
    </template>
    <DueList v-if="alerts.length" :items="alerts" @open="dialog = $event" @changed="load" />
    <p v-else class="empty">
      {{ summary.vehicleCount ? t('garage.card.empty') : t('garage.card.noVehicle') }}
    </p>
  </AppCard>
  <GarageDialogs v-model="dialog" @saved="load" />
</template>
