<script setup lang="ts">
import { computed } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import { t } from '@/i18n';
import type { VehicleDetails } from '@/services/api/garageApi';
import { formatDate, formatMoney, formatNumber } from '@/utils/format';
import {
  conditionLabel,
  DRIVETRAINS,
  featureLabel,
  FUELS,
  GEARBOXES,
  kmText,
  usageLabel,
} from './garageLabels';

/** Fiche technique, finances et suivis d'un véhicule ; seuls les champs remplis. */
const props = defineProps<{ details: VehicleDetails }>();
const emit = defineEmits<{ edit: [] }>();

const labelIn = <V extends string>(
  options: readonly { value: V; label: string }[],
  value: V | null,
): string | null => options.find((option) => option.value === value)?.label ?? null;
const number = (value: number | null, unit: string): string | null =>
  value === null ? null : `${formatNumber(value)} ${unit}`;
const money = (value: number | null): string | null => (value === null ? null : formatMoney(value));
const date = (value: string | null): string | null => (value === null ? null : formatDate(value));

const sections = computed(() => {
  const { identity, specs, finance, card } = props.details;
  return [
    {
      title: t('garage.vehicleForm.general'),
      rows: [
        [t('garage.vehicleForm.make'), identity.make],
        [t('garage.vehicleForm.model'), identity.model],
        [t('garage.vehicleForm.trim'), identity.trimLevel],
        [t('garage.vehicleForm.year'), identity.modelYear?.toString() ?? null],
        [t('garage.vehicleForm.color'), identity.color],
        [t('garage.vehicleForm.plate'), identity.licensePlate],
        [t('garage.vehicleForm.vin'), identity.vin],
        [t('garage.vehicleForm.usage'), usageLabel(card.usage)],
        [t('garage.condition.label'), conditionLabel(card.condition)],
        [t('garage.vehicleForm.features'), card.features.map(featureLabel).join(', ')],
      ],
    },
    {
      title: t('garage.vehicleForm.technical'),
      rows: [
        [t('garage.mileage.label'), kmText(card.mileageKm)],
        [t('garage.vehicleForm.power'), number(specs.powerHp, 'ch')],
        [t('garage.vehicleForm.fuel'), labelIn(FUELS, specs.fuel)],
        [t('garage.vehicleForm.gearbox'), labelIn(GEARBOXES, specs.gearbox)],
        [t('garage.vehicleForm.drivetrain'), labelIn(DRIVETRAINS, specs.drivetrain)],
      ],
    },
    {
      title: t('garage.vehicleForm.finance'),
      rows: [
        [t('garage.vehicleForm.purchasedOn'), date(finance.purchasedOn)],
        [t('garage.vehicleForm.purchasePrice'), money(finance.purchasePrice)],
        [t('garage.vehicleForm.purchaseMileage'), number(finance.purchaseMileageKm, 'km')],
        [t('garage.vehicleForm.estimatedValue'), money(finance.estimatedValue)],
        [t('garage.vehicleForm.soldOn'), date(finance.soldOn)],
        [t('garage.vehicleForm.salePrice'), money(finance.salePrice)],
      ],
    },
  ].map((section) => ({ ...section, rows: section.rows.filter(([, value]) => value) }));
});
</script>

<template>
  <div class="specs">
    <AppCard v-for="section in sections" :key="section.title" :title="section.title">
      <dl v-if="section.rows.length">
        <div v-for="[label, value] in section.rows" :key="label ?? ''" class="line">
          <dt>{{ label }}</dt>
          <dd>{{ value }}</dd>
        </div>
      </dl>
      <p v-else class="empty">
        {{ t('garage.specs.empty') }}
        <button type="button" class="specs__fill" @click="emit('edit')">
          {{ t('common.edit') }}
        </button>
      </p>
    </AppCard>
    <AppCard v-if="details.notes" :title="t('garage.vehicleForm.notes')">
      <p class="specs__notes">{{ details.notes }}</p>
    </AppCard>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.specs {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(300px, 100%), 1fr));
  align-items: start;
  gap: $space-16;

  dl,
  dd {
    margin: 0;
  }

  dt {
    flex-shrink: 0;
    color: var(--color-text-muted);
  }

  dd {
    min-width: 0;
    text-align: right;
    overflow-wrap: anywhere;
  }
}

.specs__fill {
  display: block;
  margin: $space-12 auto 0;
}

.specs__notes {
  margin: 0;
  white-space: pre-line;
}
</style>
