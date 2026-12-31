<script setup lang="ts">
import { computed, ref } from 'vue';
import BarList from '@/components/charts/BarList.vue';
import ColumnChart from '@/components/charts/ColumnChart.vue';
import SelectField from '@/components/form/SelectField.vue';
import TextField from '@/components/form/TextField.vue';
import AppCard from '@/components/ui/AppCard.vue';
import MetricCards from '@/components/ui/MetricCards.vue';
import { intlLocale, t } from '@/i18n';
import {
  garageApi,
  type ExpenseCategory,
  type LedgerEntry,
  type PeriodTotal,
  type VehicleCard,
} from '@/services/api/garageApi';
import { useToastStore } from '@/stores/toast';
import { formatDate, formatMoney, formatRoundMoney } from '@/utils/format';
import { dialogFor, today, type GarageDialog } from './garageDialogs';
import { EXPENSE_CATEGORIES, expenseCategoryLabel, maintenanceLabel } from './garageLabels';
import { usePanelData } from '@/composables/usePanelData';

/** Dépenses et statistiques d'un véhicule. Tout est calculé par le serveur. */
const props = defineProps<{
  vehicle: VehicleCard;
  /** Change quand la page a modifié des données. */
  revision: number;
}>();
const emit = defineEmits<{ open: [dialog: GarageDialog] }>();

const toast = useToastStore();
const year = new Date().getFullYear();

type Period = 'YEAR' | 'LAST_YEAR' | 'ALL' | 'CUSTOM';
const PERIODS: readonly { value: Period; label: string }[] = [
  { value: 'YEAR', label: t('garage.expenses.periodYear') },
  { value: 'LAST_YEAR', label: t('garage.expenses.periodLastYear') },
  { value: 'ALL', label: t('garage.expenses.periodAll') },
  { value: 'CUSTOM', label: t('garage.expenses.periodCustom') },
];
const period = ref<Period | null>('YEAR');
const from = ref<string | null>(`${String(year)}-01-01`);
const to = ref<string | null>(today());
const category = ref<ExpenseCategory | null>(null);

const range = computed<{ from?: string; to?: string }>(() => {
  const wholeYear = (y: number) => ({ from: `${String(y)}-01-01`, to: `${String(y)}-12-31` });
  switch (period.value) {
    case 'YEAR':
      return wholeYear(year);
    case 'LAST_YEAR':
      return wholeYear(year - 1);
    case 'CUSTOM':
      return { from: from.value ?? undefined, to: to.value ?? undefined };
    default:
      return {};
  }
});

const { data: report, failed } = usePanelData(
  () =>
    garageApi.expenses(props.vehicle.id, today(), {
      category: category.value ?? undefined,
      ...range.value,
    }),
  () => [props.revision, props.vehicle.id, category.value, range.value],
);

const metrics = computed(() => {
  if (!report.value) return [];
  const { total, purchase, costPerKm } = report.value;
  return [
    {
      label: t('garage.expenses.total'),
      value: formatRoundMoney(total),
      detail: t('garage.expenses.totalDetail'),
    },
    ...(purchase > 0
      ? [
          {
            label: t('garage.expenses.acquisition'),
            value: formatRoundMoney(purchase),
            detail: t('garage.expenses.acquisitionDetail'),
          },
        ]
      : []),
    ...(costPerKm !== null
      ? [
          {
            label: t('garage.expenses.costPerKmLabel'),
            value: formatMoney(costPerKm),
            detail: t('garage.expenses.costPerKmDetail'),
          },
        ]
      : []),
  ];
});

const isEmpty = (periods: readonly PeriodTotal[]): boolean => periods.every((p) => p.total === 0);
const months = computed(() =>
  (report.value?.byMonth ?? []).map((month) => {
    const date = new Date(`${month.period}-15T12:00:00`);
    return {
      key: month.period,
      label: date.toLocaleDateString(intlLocale(), { month: 'narrow' }),
      title: date.toLocaleDateString(intlLocale(), { month: 'long', year: 'numeric' }),
      value: month.total,
    };
  }),
);
const categoryBars = computed(() =>
  (report.value?.byCategory ?? []).map((entry) => ({
    key: entry.category,
    label: expenseCategoryLabel(entry.category),
    value: entry.total,
    text: formatMoney(entry.total),
  })),
);
const yearBars = computed(() =>
  (report.value?.byYear ?? []).map((entry) => ({
    key: entry.period,
    label: entry.period,
    value: entry.total,
    text: formatMoney(entry.total),
  })),
);

const labelOf = (entry: LedgerEntry): string => {
  if (entry.origin === 'PURCHASE') return t('garage.expenses.purchaseOf');
  return entry.kind ? maintenanceLabel(entry.kind, entry.title) : (entry.title ?? '');
};

/** Ouvre l'opération d'où vient la dépense : le montant ne se modifie qu'à un seul endroit. */
async function open(entry: LedgerEntry): Promise<void> {
  const { vehicle } = props;
  try {
    if (entry.origin === 'PURCHASE') {
      emit('open', { kind: 'vehicle', details: await garageApi.vehicle(vehicle.id, today()) });
      return;
    }
    if (entry.origin === 'MANUAL') {
      emit('open', { kind: 'expense', vehicle, entry });
      return;
    }
    const kind = entry.origin === 'MAINTENANCE' ? 'maintenance' : 'upgrade';
    const dialog = await dialogFor(vehicle, kind, entry.id);
    if (dialog) emit('open', dialog);
  } catch {
    toast.notify(t('garage.loadError'));
  }
}
</script>

<template>
  <div class="expenses">
    <div class="expenses__filters">
      <SelectField
        v-model="category"
        :label="t('garage.expenseForm.category')"
        :options="EXPENSE_CATEGORIES"
        :empty="t('garage.expenses.all')"
      />
      <SelectField v-model="period" :label="t('garage.expenses.period')" :options="PERIODS" />
      <template v-if="period === 'CUSTOM'">
        <TextField v-model="from" type="date" :label="t('garage.expenses.periodFrom')" />
        <TextField v-model="to" type="date" :label="t('garage.expenses.periodTo')" />
      </template>
    </div>

    <div v-if="failed" class="box empty" role="alert">{{ t('garage.loadError') }}</div>
    <template v-else-if="report">
      <MetricCards :metrics="metrics" />
      <div v-if="!isEmpty(report.byMonth) || categoryBars.length" class="split expenses__split">
        <AppCard :title="t('garage.expenses.byMonth')">
          <ColumnChart
            v-if="!isEmpty(report.byMonth)"
            :label="t('garage.expenses.byMonth')"
            :columns="months"
            :format="formatRoundMoney"
          />
          <p v-else class="empty">{{ t('garage.expenses.empty') }}</p>
        </AppCard>
        <AppCard :title="t('garage.expenses.byCategory')">
          <BarList :bars="categoryBars" />
        </AppCard>
        <AppCard v-if="yearBars.length > 1" :title="t('garage.expenses.byYear')">
          <BarList :bars="yearBars" />
        </AppCard>
      </div>

      <AppCard :title="t('garage.expenses.list')">
        <button
          v-for="entry in report.entries"
          :key="entry.origin + entry.id"
          type="button"
          class="line expenses__entry"
          @click="open(entry)"
        >
          <span class="expenses__what">
            <b>{{ labelOf(entry) }}</b>
            <small>{{
              [
                entry.spentOn ? formatDate(entry.spentOn) : t('garage.expenses.noDate'),
                entry.supplier,
              ]
                .filter(Boolean)
                .join(' · ')
            }}</small>
          </span>
          <span class="tag">{{ expenseCategoryLabel(entry.category) }}</span>
          <b class="tabular">{{ formatMoney(entry.amount) }}</b>
        </button>
        <p v-if="!report.entries.length" class="empty">{{ t('garage.expenses.empty') }}</p>
      </AppCard>
    </template>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.expenses {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: $space-16;
}

.expenses__filters {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: $space-12;

  > :deep(.field) {
    flex: 0 1 190px;
  }

  @include below($breakpoint-mobile) {
    > :deep(.field) {
      flex: 1 1 140px;
    }
  }
}

.expenses__split {
  margin-top: 0;

  // Nombre impair de cartes : la dernière occupe toute la ligne.
  > :last-child:nth-child(odd) {
    grid-column: 1 / -1;
  }
}

.expenses__entry {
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

.expenses__what {
  display: grid;
  flex: 1;
  gap: $space-2;
  min-width: 0;
}
</style>
