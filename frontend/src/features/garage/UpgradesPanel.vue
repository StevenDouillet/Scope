<script setup lang="ts">
import { computed, ref } from 'vue';
import AppIcon from '@/components/ui/AppIcon.vue';
import type { IconName } from '@/components/ui/icons';
import KanbanBoard from '@/components/ui/KanbanBoard.vue';
import MetricCards from '@/components/ui/MetricCards.vue';
import { placeInColumn } from '@/features/workitems/boardOrder';
import { t } from '@/i18n';
import {
  garageApi,
  type Upgrade,
  type UpgradeStatus,
  type VehicleCard,
} from '@/services/api/garageApi';
import { useToastStore } from '@/stores/toast';
import { formatDate, formatMoney, formatRoundMoney } from '@/utils/format';
import type { GarageDialog } from './garageDialogs';
import {
  priorityLabel,
  UPGRADE_COLUMNS,
  upgradeCategoryLabel,
  upgradeStatusLabel,
} from './garageLabels';
import UpgradeCard from './UpgradeCard.vue';
import { usePanelData } from '@/composables/usePanelData';

/** Améliorations d'un véhicule, en kanban ou en liste. */
const props = defineProps<{
  vehicle: VehicleCard;
  revision: number;
}>();
const emit = defineEmits<{ open: [dialog: GarageDialog]; changed: [] }>();

const toast = useToastStore();
type View = 'BOARD' | 'LIST';
const view = ref<View>('BOARD');
const VIEWS: readonly { value: View; label: string; icon: IconName }[] = [
  { value: 'BOARD', label: t('garage.upgrades.board'), icon: 'board' },
  { value: 'LIST', label: t('garage.upgrades.list'), icon: 'list' },
];

const {
  data: board,
  failed,
  reload,
} = usePanelData(
  () => garageApi.upgrades(props.vehicle.id),
  () => [props.revision, props.vehicle.id],
);

const metrics = computed(() =>
  board.value
    ? [
        {
          label: t('garage.upgrades.budget'),
          value: formatRoundMoney(board.value.plannedBudget),
          detail: t('garage.upgrades.budgetDetail'),
        },
        {
          label: t('garage.upgrades.spent'),
          value: formatRoundMoney(board.value.spent),
          detail: t('garage.upgrades.spentDetail'),
        },
      ]
    : [],
);

const statusOf = (upgrade: Upgrade): UpgradeStatus => upgrade.status;

function edit(upgrade: Upgrade): void {
  emit('open', { kind: 'upgrade', vehicle: props.vehicle, upgrade });
}

function create(status: UpgradeStatus): void {
  emit('open', { kind: 'upgrade', vehicle: props.vehicle, status });
}

/** « ＋ » d'une colonne : la fenêtre complète remplace la saisie rapide du kanban. */
const creating = computed<UpgradeStatus | null>({
  get: () => null,
  set: (status) => {
    if (status) create(status);
  },
});

/** Glisser-déposer : affiché aussitôt, puis relu depuis le serveur. */
async function move(id: string, status: UpgradeStatus, beforeId: string | null): Promise<void> {
  if (!board.value) return;
  const upgrades = board.value.upgrades.map((upgrade) => ({ ...upgrade }));
  const moved = upgrades.find((upgrade) => upgrade.id === id);
  if (!moved) return;
  const statusChanged = moved.status !== status;
  moved.status = status;
  const ids = placeInColumn(upgrades, moved, beforeId);
  board.value = {
    ...board.value,
    upgrades: upgrades.sort((a, b) => a.position - b.position),
  };
  try {
    if (statusChanged) await garageApi.setUpgradeStatus(id, status);
    await garageApi.orderUpgrades(ids);
    emit('changed');
  } catch {
    toast.notify(t('common.saveError'));
  }
  await reload();
  // Réalisée sans coût réel : c'est le moment de le saisir, il entre alors dans les dépenses.
  const saved = board.value.upgrades.find((upgrade) => upgrade.id === id);
  if (statusChanged && saved?.status === 'DONE' && saved.actualCost === null) edit(saved);
}
</script>

<template>
  <div class="upgrades">
    <div v-if="failed" class="box empty" role="alert">{{ t('garage.loadError') }}</div>
    <template v-else-if="board">
      <MetricCards :metrics="metrics" />
      <div class="upgrades__bar">
        <div class="upgrades__views" role="group" :aria-label="t('garage.upgrades.view')">
          <button
            v-for="option in VIEWS"
            :key="option.value"
            type="button"
            :aria-pressed="view === option.value"
            @click="view = option.value"
          >
            <AppIcon :name="option.icon" :size="15" />{{ option.label }}
          </button>
        </div>
      </div>
      <KanbanBoard
        v-if="view === 'BOARD'"
        v-model:creating="creating"
        :columns="UPGRADE_COLUMNS"
        :items="board.upgrades"
        :status-of="statusOf"
        :create-label="t('garage.actions.upgrade')"
        move-picker
        @move="move"
      >
        <template #card="{ item }">
          <UpgradeCard :upgrade="item" @open="edit(item)" />
        </template>
      </KanbanBoard>
      <div v-else class="box">
        <button
          v-for="upgrade in board.upgrades"
          :key="upgrade.id"
          type="button"
          class="line upgrades__line"
          @click="edit(upgrade)"
        >
          <span class="upgrades__what">
            <b>{{ upgrade.title }}</b>
            <small>{{
              [
                upgradeCategoryLabel(upgrade.category),
                `${t('garage.upgradeForm.priority')} : ${priorityLabel(upgrade.priority)}`,
                upgrade.doneOn && formatDate(upgrade.doneOn),
              ]
                .filter(Boolean)
                .join(' · ')
            }}</small>
          </span>
          <span class="tag">{{ upgradeStatusLabel(upgrade.status) }}</span>
          <b class="tabular">{{ formatMoney(upgrade.actualCost ?? upgrade.estimatedCost ?? 0) }}</b>
        </button>
        <p v-if="!board.upgrades.length" class="empty">{{ t('garage.upgrades.empty') }}</p>
      </div>
    </template>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.upgrades {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: $space-16;
}

.upgrades__bar {
  display: flex;
  justify-content: flex-end;
}

// Une seule pièce : l'affichage choisi ressort du fond commun.
.upgrades__views {
  display: flex;
  gap: $space-2;
  padding: $space-3;
  background: var(--input-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-column;

  button {
    display: flex;
    align-items: center;
    gap: $space-7;
    padding: $space-6 $space-12;
    font-size: $font-size-13;
    color: var(--color-text-muted);
    background: none;
    border: 0;
    border-radius: $radius-field;

    &:hover {
      color: var(--color-text-primary);
    }

    &[aria-pressed='true'] {
      color: var(--color-text-primary);
      background: var(--sidebar-active-item-background);
    }

    @include touch {
      min-height: $touch-target-size;
    }
  }
}

.upgrades__line {
  width: 100%;
  text-align: left;
  background: none;
  border-width: 0 0 $border-width;
  border-color: var(--color-border);
  border-radius: 0;
  padding-inline: 0;

  &:hover b:first-child {
    color: var(--color-primary-light);
  }
}

.upgrades__what {
  display: grid;
  flex: 1;
  gap: $space-2;
  min-width: 0;
}
</style>
