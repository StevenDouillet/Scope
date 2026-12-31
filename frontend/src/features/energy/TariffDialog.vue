<script setup lang="ts">
import { reactive } from 'vue';
import FormModal from '@/components/form/FormModal.vue';
import NumberField from '@/components/form/NumberField.vue';
import SegmentedControl from '@/components/ui/SegmentedControl.vue';
import { t } from '@/i18n';
import { energyApi, type Tariff } from '@/services/api/energyApi';

/** Prix de l'électricité, pour estimer le coût. */
const props = defineProps<{ tariff: Tariff | null }>();
const emit = defineEmits<{ saved: []; close: [] }>();

const MAX_RANGES = 3;
const OPTIONS = [
  { value: 'BASE', label: t('energy.tariff.base') },
  { value: 'OFF_PEAK', label: t('energy.tariff.offPeak') },
] as const;

const { tariff } = props;
const draft = reactive({
  option: tariff?.offPeakPrice != null ? 'OFF_PEAK' : 'BASE',
  price: tariff?.price ?? null,
  offPeakPrice: tariff?.offPeakPrice ?? null,
  monthlyFee: tariff?.monthlyFee ?? null,
  ranges: tariff?.offPeakRanges.length
    ? tariff.offPeakRanges.map(({ start, end }) => ({
        start: start.slice(0, 5),
        end: end.slice(0, 5),
      }))
    : [{ start: '22:00', end: '06:00' }],
});

function save(): Promise<unknown> {
  const offPeak = draft.option === 'OFF_PEAK';
  return energyApi.changeTariff({
    price: draft.price ?? 0,
    offPeakPrice: offPeak ? draft.offPeakPrice : null,
    offPeakRanges: offPeak ? draft.ranges : [],
    monthlyFee: draft.monthlyFee ?? 0,
  });
}
</script>

<template>
  <FormModal
    :title="t('energy.tariff.title')"
    :save="save"
    @saved="emit('saved')"
    @close="emit('close')"
  >
    <SegmentedControl v-model="draft.option" :options="OPTIONS" />
    <div class="field-row">
      <NumberField
        v-model="draft.price"
        required
        unit="€"
        :step="0.00001"
        :max="10"
        :label="draft.option === 'BASE' ? t('energy.tariff.price') : t('energy.tariff.peakPrice')"
      />
      <NumberField
        v-if="draft.option === 'OFF_PEAK'"
        v-model="draft.offPeakPrice"
        required
        unit="€"
        :step="0.00001"
        :max="10"
        :label="t('energy.tariff.offPeakPrice')"
      />
    </div>
    <NumberField
      v-model="draft.monthlyFee"
      required
      unit="€"
      :step="0.01"
      :max="1000"
      :label="t('energy.tariff.monthlyFee')"
    />
    <fieldset v-if="draft.option === 'OFF_PEAK'" class="ranges">
      <legend>{{ t('energy.tariff.ranges') }}</legend>
      <div v-for="(range, index) in draft.ranges" :key="index" class="ranges__row">
        <input v-model="range.start" type="time" required :aria-label="t('energy.tariff.start')" />
        →
        <input v-model="range.end" type="time" required :aria-label="t('energy.tariff.end')" />
        <button
          v-if="draft.ranges.length > 1"
          type="button"
          :aria-label="t('energy.tariff.removeRange')"
          @click="draft.ranges.splice(index, 1)"
        >
          ×
        </button>
      </div>
      <button
        v-if="draft.ranges.length < MAX_RANGES"
        type="button"
        @click="draft.ranges.push({ start: '12:30', end: '14:30' })"
      >
        ＋ {{ t('energy.tariff.addRange') }}
      </button>
    </fieldset>
    <small>{{ t('energy.tariff.note') }}</small>
  </FormModal>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.ranges {
  display: grid;
  gap: $space-8;
  justify-items: start;
  margin: 0;
  padding: 0;
  border: 0;

  legend {
    margin-bottom: $space-6;
    padding: 0;
    font-size: $font-size-12;
    color: var(--color-text-secondary);
  }
}

.ranges__row {
  display: flex;
  align-items: center;
  gap: $space-8;
}
</style>
