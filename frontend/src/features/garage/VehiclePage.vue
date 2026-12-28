<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import DropdownMenu from '@/components/ui/DropdownMenu.vue';
import PageSkeleton from '@/components/ui/PageSkeleton.vue';
import { useFreshData } from '@/composables/useFreshData';
import { t } from '@/i18n';
import { ApiError } from '@/services/api/apiError';
import { garageApi, type HistoryEvent, type VehicleDetails } from '@/services/api/garageApi';
import { useCountersStore } from '@/stores/counters';
import { useToastStore } from '@/stores/toast';
import DocumentsPanel from './DocumentsPanel.vue';
import ExpensesPanel from './ExpensesPanel.vue';
import { dialogFor, today, type GarageDialog, type OperationKind } from './garageDialogs';
import GarageDialogs from './GarageDialogs.vue';
import HistoryPanel from './HistoryPanel.vue';
import MaintenancePanel from './MaintenancePanel.vue';
import SpecsPanel from './SpecsPanel.vue';
import UpgradesPanel from './UpgradesPanel.vue';
import VehicleHero from './VehicleHero.vue';
import VehicleOverview from './VehicleOverview.vue';

/** Fiche d'un véhicule : bandeau photo, actions rapides et onglets. */

const route = useRoute();
const router = useRouter();
const toast = useToastStore();
const counters = useCountersStore();

const vehicleId = String(route.params.id);
const details = ref<VehicleDetails | null>(null);
const state = ref<'loading' | 'ready' | 'missing' | 'error'>('loading');
/** Augmente à chaque rechargement : les onglets relisent alors leurs données. */
const revision = ref(0);
const dialog = ref<GarageDialog | null>(null);

async function load(): Promise<void> {
  try {
    details.value = await garageApi.vehicle(vehicleId, today());
    state.value = 'ready';
    revision.value += 1;
  } catch (e) {
    state.value = e instanceof ApiError && e.status === 404 ? 'missing' : 'error';
  }
}
useFreshData(load);

/** Une modification peut changer les alertes, donc le compteur du menu. */
async function onChanged(): Promise<void> {
  await Promise.all([load(), counters.refresh()]);
}

type Tab = 'overview' | 'maintenance' | 'expenses' | 'upgrades' | 'documents' | 'history' | 'specs';
const TABS: readonly { value: Tab; label: string }[] = [
  { value: 'overview', label: t('garage.tabs.overview') },
  { value: 'maintenance', label: t('garage.tabs.maintenance') },
  { value: 'expenses', label: t('garage.tabs.expenses') },
  { value: 'upgrades', label: t('garage.tabs.upgrades') },
  { value: 'documents', label: t('garage.tabs.documents') },
  { value: 'history', label: t('garage.tabs.history') },
  { value: 'specs', label: t('garage.tabs.specs') },
];
const tab = computed<Tab>({
  get: () => TABS.find((option) => option.value === route.query.tab)?.value ?? 'overview',
  set: (next) => void router.replace({ query: next === 'overview' ? {} : { tab: next } }),
});

/** Barre d'onglets défilante sur mobile : l'onglet ouvert reste visible. */
const tabBar = ref<HTMLElement | null>(null);
watch([tab, () => details.value !== null], async () => {
  await nextTick();
  tabBar.value
    ?.querySelector('[aria-selected="true"]')
    ?.scrollIntoView({ block: 'nearest', inline: 'center' });
});

const vehicle = computed(() => details.value?.card ?? null);

type Addition = Exclude<GarageDialog['kind'], 'vehicle'> | 'reminder';
/** Ce que propose le bouton « Ajouter », sur tous les onglets. */
const additions = computed<{ value: Addition; label: string; icon: string }[]>(() => [
  { value: 'maintenance', label: t('garage.actions.maintenance'), icon: '🔧' },
  { value: 'schedule', label: t('garage.actions.schedule'), icon: '📅' },
  { value: 'expense', label: t('garage.actions.expense'), icon: '💶' },
  { value: 'upgrade', label: t('garage.actions.upgrade'), icon: '✨' },
  { value: 'document', label: t('garage.actions.document'), icon: '📄' },
  ...(vehicle.value?.features.includes('MILEAGE')
    ? [{ value: 'mileage' as const, label: t('garage.actions.mileage'), icon: '🧭' }]
    : []),
  { value: 'reminder', label: t('garage.actions.reminder'), icon: '⏰' },
]);

function add(kind: Addition): void {
  if (!vehicle.value) return;
  dialog.value =
    kind === 'reminder'
      ? { kind: 'schedule', vehicle: vehicle.value, reminder: true }
      : { kind, vehicle: vehicle.value };
}

function editVehicle(): void {
  if (details.value) dialog.value = { kind: 'vehicle', details: details.value };
}

const OPERATIONS: Partial<Record<HistoryEvent['type'], OperationKind>> = {
  MAINTENANCE: 'maintenance',
  REPAIR: 'maintenance',
  UPGRADE: 'upgrade',
  EXPENSE: 'expense',
  DOCUMENT: 'document',
};

/** Ouvre l'élément d'un événement ; achat et vente se modifient dans la fiche. */
async function openEvent(event: HistoryEvent): Promise<void> {
  if (!vehicle.value) return;
  const operation = OPERATIONS[event.type];
  if (event.type === 'MILEAGE') {
    dialog.value = { kind: 'mileage', vehicle: vehicle.value };
  } else if (!operation) {
    editVehicle();
  } else {
    try {
      dialog.value = await dialogFor(vehicle.value, operation, event.id);
    } catch {
      toast.notify(t('garage.loadError'));
    }
  }
}

async function run(action: () => Promise<unknown>): Promise<boolean> {
  try {
    await action();
    return true;
  } catch {
    toast.notify(t('common.saveError'));
    return false;
  }
}

async function toggleArchived(): Promise<void> {
  const card = vehicle.value;
  if (!card) return;
  if (!card.archived && !window.confirm(t('garage.confirmArchive', { name: card.name }))) return;
  if (await run(() => garageApi.setArchived(card.id, !card.archived))) await onChanged();
}

async function remove(): Promise<void> {
  const card = vehicle.value;
  if (!card || !window.confirm(t('garage.confirmDelete', { name: card.name }))) return;
  if (await run(() => garageApi.deleteVehicle(card.id))) {
    void counters.refresh();
    await router.push({ name: 'garage' });
  }
}
</script>

<template>
  <RouterLink :to="{ name: 'garage' }" class="vehicle__back">← {{ t('garage.back') }}</RouterLink>

  <div v-if="state === 'missing'" class="box empty">{{ t('garage.notFound') }}</div>
  <div v-else-if="state === 'error' && !details" class="box empty" role="alert">
    {{ t('garage.loadError') }}
  </div>
  <template v-else-if="details && vehicle">
    <VehicleHero
      :details="details"
      @edit="editVehicle"
      @mileage="add('mileage')"
      @archive="toggleArchived"
      @remove="remove"
    />

    <div class="vehicle__bar">
      <div ref="tabBar" class="vehicle__tabs" role="tablist">
        <button
          v-for="option in TABS"
          :key="option.value"
          type="button"
          role="tab"
          :aria-selected="tab === option.value"
          :class="{ 'vehicle__tab--on': tab === option.value }"
          @click="tab = option.value"
        >
          {{ option.label }}
        </button>
      </div>
      <DropdownMenu
        :label="t('garage.actions.add')"
        :items="additions"
        primary
        class="vehicle__add"
        @select="add"
      >
        ＋<span class="vehicle__add-label"> {{ t('garage.actions.add') }}</span>
      </DropdownMenu>
    </div>

    <VehicleOverview
      v-if="tab === 'overview'"
      :details="details"
      :revision="revision"
      @open="dialog = $event"
      @open-event="openEvent"
      @changed="onChanged"
      @history="tab = 'history'"
    />
    <MaintenancePanel
      v-else-if="tab === 'maintenance'"
      :vehicle="vehicle"
      :revision="revision"
      @open="dialog = $event"
      @changed="onChanged"
    />
    <ExpensesPanel
      v-else-if="tab === 'expenses'"
      :vehicle="vehicle"
      :revision="revision"
      @open="dialog = $event"
    />
    <UpgradesPanel
      v-else-if="tab === 'upgrades'"
      :vehicle="vehicle"
      :revision="revision"
      @open="dialog = $event"
      @changed="onChanged"
    />
    <DocumentsPanel
      v-else-if="tab === 'documents'"
      :vehicle="vehicle"
      :revision="revision"
      @open="dialog = $event"
    />
    <HistoryPanel
      v-else-if="tab === 'history'"
      :vehicle="vehicle"
      :revision="revision"
      @open="openEvent"
    />
    <SpecsPanel v-else :details="details" @edit="editVehicle" />
  </template>
  <PageSkeleton v-else variant="tiles" />

  <GarageDialogs v-model="dialog" @saved="onChanged" />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.vehicle__back {
  display: inline-block;
  margin-bottom: $space-12;
  font-size: $font-size-13;
  color: var(--color-text-muted);
  text-decoration: none;

  &:hover {
    color: var(--color-primary-light);
  }
}

.vehicle__bar {
  display: flex;
  align-items: center;
  gap: $space-12;
  margin: $space-16 0 $space-18;
  border-bottom: $border-width solid var(--color-border);
}

.vehicle__add {
  flex-shrink: 0;
  padding-bottom: $space-6;
}

.vehicle__add-label {
  @include below($breakpoint-mobile) {
    display: none;
  }
}

.vehicle__tabs {
  display: flex;
  flex: 1;
  gap: $space-4;
  min-width: 0;
  overflow-x: auto;
  scrollbar-width: none;

  button {
    flex-shrink: 0;
    padding: $space-10 $space-14;
    color: var(--color-text-secondary);
    background: none;
    border: 0;
    border-bottom: 2px solid transparent;
    border-radius: 0;

    &:hover {
      color: var(--color-text-primary);
    }
  }

  .vehicle__tab--on {
    color: var(--color-primary-light);
    border-bottom-color: var(--color-primary);
  }
}
</style>
