<script setup lang="ts">
import { computed } from 'vue';

/**
 * Colonnes dans le temps. Le montant d'une période s'affiche au survol ou au clavier, et un
 * tableau équivalent est lu par les lecteurs d'écran.
 */
const props = defineProps<{
  /** Nom du graphique, pour les lecteurs d'écran. */
  label: string;
  columns: readonly { key: string; label: string; title: string; value: number }[];
  format: (value: number) => string;
}>();

/** Graduation haute « ronde » : 1, 2 ou 5 fois une puissance de dix. */
function niceCeil(value: number): number {
  if (value <= 0) return 1;
  const power = 10 ** Math.floor(Math.log10(value));
  const factor = [1, 2, 5, 10].find((candidate) => value <= candidate * power) ?? 10;
  return factor * power;
}

const top = computed(() => niceCeil(Math.max(...props.columns.map((column) => column.value), 0)));
/** Peu de libellés pour beaucoup de colonnes : ils peuvent déborder de la leur. */
const sparse = computed(() => props.columns.some((column) => !column.label));
/** Aux bords du graphique, l'infobulle s'aligne sur sa colonne pour rester dans la carte. */
function edgeOf(index: number): string | undefined {
  const count = props.columns.length;
  if (index / count < 0.25) return 'chart__slot--first';
  return (count - 1 - index) / count < 0.25 ? 'chart__slot--last' : undefined;
}
const heightOf = (value: number): string => `${String((value / top.value) * 100)}%`;
</script>

<template>
  <figure class="chart">
    <div class="chart__plot" aria-hidden="true">
      <div class="chart__axis tabular">
        <small>{{ format(top) }}</small>
        <small>{{ format(top / 2) }}</small>
        <small>{{ format(0) }}</small>
      </div>
      <div class="chart__columns">
        <div
          v-for="(column, index) in columns"
          :key="column.key"
          class="chart__slot"
          :class="edgeOf(index)"
          tabindex="0"
        >
          <div class="chart__bar"><i :style="{ height: heightOf(column.value) }"></i></div>
          <small class="chart__label" :class="{ 'chart__label--sparse': sparse }">{{
            column.label
          }}</small>
          <div class="chart__tooltip">
            {{ column.title }}<b class="tabular">{{ format(column.value) }}</b>
          </div>
        </div>
      </div>
    </div>
    <table class="visually-hidden">
      <caption>
        {{
          label
        }}
      </caption>
      <tbody>
        <tr v-for="column in columns" :key="column.key">
          <th scope="row">{{ column.title }}</th>
          <td>{{ format(column.value) }}</td>
        </tr>
      </tbody>
    </table>
  </figure>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

$plot-height: 180px;
$label-height: 22px;

.chart {
  position: relative;
  margin: 0;
}

.chart__plot {
  display: flex;
  gap: $space-10;
}

.chart__axis {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  height: $plot-height;
  text-align: right;
  white-space: nowrap;

  // Chiffres centrés sur leur ligne.
  small {
    font-size: $font-size-11;
    line-height: 0;
  }
}

.chart__columns {
  position: relative;
  display: flex;
  flex: 1;
  min-width: 0;
  height: $plot-height + $label-height;

  // Lignes de repère : haut, milieu et base.
  background-image:
    linear-gradient(var(--color-border), var(--color-border)),
    linear-gradient(var(--color-border), var(--color-border)),
    linear-gradient(var(--color-border-stronger), var(--color-border-stronger));
  background-position:
    0 0,
    0 calc($plot-height / 2),
    0 $plot-height;
  background-size: 100% 1px;
  background-repeat: no-repeat;
}

.chart__slot {
  position: relative;
  flex: 1;
  min-width: 0;
  outline: none;

  &:hover .chart__bar,
  &:focus-visible .chart__bar {
    filter: brightness(1.2);
  }
}

.chart__bar {
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  width: min(24px, 70%);
  height: $plot-height;
  margin: 0 auto;

  i {
    flex-shrink: 0;
    background: var(--chart-bar);
    border-radius: 4px 4px 0 0;
  }
}

.chart__label {
  display: block;
  overflow: hidden;
  font-size: $font-size-11;
  line-height: $label-height;
  text-align: center;
}

.chart__label--sparse {
  display: flex;
  justify-content: center;
  overflow: visible;
  white-space: nowrap;
}

.chart__tooltip {
  position: absolute;
  bottom: calc(100% - 60px);
  left: 50%;
  z-index: 2;
  display: none;
  gap: $space-4;
  padding: $space-10 $space-12;
  transform: translateX(-50%);
  white-space: nowrap;
  font-size: $font-size-12;
  background: var(--color-surface-raised);
  border: $border-width solid var(--color-border-stronger);
  border-radius: $radius-sm;
  pointer-events: none;

  .chart__slot:hover &,
  .chart__slot:focus-visible & {
    display: grid;
  }

  .chart__slot--first & {
    left: 0;
    transform: none;
  }

  .chart__slot--last & {
    left: auto;
    right: 0;
    transform: none;
  }
}
</style>
