<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, useTemplateRef } from 'vue';
import type { HourlyPoint } from '@/services/api/weatherApi';
import { t } from '@/i18n';
import { isoTime } from '@/utils/date';

const props = defineProps<{ points: HourlyPoint[] }>();

const HEIGHT = 180;
const PAD_TOP = 18;
const PAD_BOTTOM = 26;
const TICKS = [0, 6, 12, 18, 24];

// Le SVG est dessiné à la largeur réelle du conteneur pour garder un texte net.
const root = useTemplateRef<HTMLDivElement>('root');
const width = ref(0);
let observer: ResizeObserver | null = null;

onMounted(() => {
  if (!root.value) return;
  width.value = root.value.clientWidth;
  if (typeof ResizeObserver === 'undefined') return;
  observer = new ResizeObserver(() => {
    if (root.value) width.value = root.value.clientWidth;
  });
  observer.observe(root.value);
});
onUnmounted(() => observer?.disconnect());

const chartWidth = computed(() => Math.max(300, width.value));
const temperatures = computed(() => props.points.map((point) => point.temperature));
const low = computed(() => Math.min(...temperatures.value));
const high = computed(() => Math.max(...temperatures.value));
const highIndex = computed(() => temperatures.value.indexOf(high.value));

const x = (index: number): number =>
  (index / Math.max(1, props.points.length - 1)) * chartWidth.value;
const y = (temperature: number): number =>
  PAD_TOP +
  (1 - (temperature - low.value) / Math.max(high.value - low.value, 2)) *
    (HEIGHT - PAD_TOP - PAD_BOTTOM);

const line = computed(() =>
  props.points
    .map(
      (point, index) =>
        `${index ? 'L' : 'M'}${x(index).toFixed(1)} ${y(point.temperature).toFixed(1)}`,
    )
    .join(' '),
);
const area = computed(
  () =>
    `${line.value} L ${String(chartWidth.value)} ${String(HEIGHT - PAD_BOTTOM)} L 0 ${String(HEIGHT - PAD_BOTTOM)} Z`,
);

function tickLabel(index: number): string {
  if (index === 0) return t('weather.chart.nowShort');
  const point = props.points[index];
  return point ? `${point.time.slice(11, 13)}h` : '';
}

const tickAnchor = (index: number): string =>
  index === 0 ? 'start' : index === 24 ? 'end' : 'middle';

const rainHeight = (point: HourlyPoint): number => (point.precipitationProbability / 100) * 30;
const rainOpacity = (point: HourlyPoint): number => 0.15 + point.precipitationProbability / 250;
</script>

<template>
  <div ref="root" class="chart">
    <div class="chart__head">
      <span
        >{{ t('weather.chart.temperature') }} <b>°C</b> · {{ t('weather.chart.rain') }}
        <b class="chart__blue">%</b></span
      ><span>{{ t('weather.chart.next24h') }}</span>
    </div>
    <template v-if="points.length > 1 && width > 0">
      <svg
        :viewBox="`0 0 ${chartWidth} ${HEIGHT}`"
        role="img"
        :aria-label="t('weather.chart.label')"
      >
        <defs>
          <linearGradient id="scope-area" x1="0" x2="0" y1="0" y2="1">
            <stop offset="0" class="chart__stop" stop-opacity=".32" />
            <stop offset="1" class="chart__stop" stop-opacity="0" />
          </linearGradient>
          <linearGradient id="scope-line" x1="0" x2="1">
            <stop offset="0" class="chart__stop" />
            <stop offset=".55" class="chart__stop chart__stop--blue" />
            <stop offset="1" class="chart__stop" />
          </linearGradient>
        </defs>
        <template v-for="index in TICKS" :key="index">
          <line
            :x1="x(index)"
            :x2="x(index)"
            :y1="PAD_TOP - 6"
            :y2="HEIGHT - PAD_BOTTOM"
            class="chart__grid"
          />
          <text :x="x(index)" :y="HEIGHT - 8" :text-anchor="tickAnchor(index)">
            {{ tickLabel(index) }}
          </text>
        </template>
        <rect
          v-for="(point, index) in points"
          :key="point.time"
          :x="x(index) - 3"
          :y="HEIGHT - PAD_BOTTOM - rainHeight(point)"
          width="6"
          :height="rainHeight(point)"
          rx="1"
          class="chart__rain"
          :fill-opacity="rainOpacity(point)"
        />
        <path :d="area" fill="url(#scope-area)" stroke="none" />
        <path :d="line" stroke="url(#scope-line)" stroke-width="2.2" />
        <circle
          :cx="x(0)"
          :cy="y(temperatures[0] ?? 0)"
          r="4.5"
          class="chart__now"
          stroke-width="2.2"
        />
        <circle :cx="x(highIndex)" :cy="y(high)" r="3.5" class="chart__high" stroke="none" />
      </svg>
      <div class="chart__foot">
        <span>{{ t('weather.chart.low', { value: Math.round(low) }) }}</span>
        <span>{{ t('weather.chart.now', { value: Math.round(temperatures[0] ?? 0) }) }}</span>
        <span class="chart__hi">{{
          t('weather.chart.high', {
            value: Math.round(high),
            time: isoTime(points[highIndex]?.time),
          })
        }}</span>
      </div>
    </template>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.chart {
  display: flex;
  flex-direction: column;
}

.chart__head {
  display: flex;
  justify-content: space-between;
  font-size: $font-size-10;
  letter-spacing: 1.5px;
  color: var(--color-text-muted);
  margin-bottom: $space-8;

  b {
    color: var(--color-text-primary);
    font-weight: $font-weight-semibold;
  }
}

.chart__head .chart__blue {
  color: var(--color-info);
}

svg {
  width: 100%;
  height: auto;
  overflow: visible;
}

.chart__stop {
  stop-color: var(--color-primary);
}

.chart__stop--blue {
  stop-color: var(--color-info);
}

.chart__grid {
  stroke: var(--color-border);
  stroke-dasharray: 2 4;
  stroke-width: 1;
}

.chart__rain {
  fill: var(--color-info);
}

.chart__now {
  fill: var(--chart-marker-background);
  stroke: var(--color-primary);
}

.chart__high {
  fill: var(--color-warning);
}

text {
  fill: var(--color-text-muted);
  stroke: none;
  font-size: $font-size-11;
  font-family: $font-family-base;
}

.chart__foot {
  display: flex;
  justify-content: space-between;
  font-size: $font-size-12;
  color: var(--color-text-muted);
  margin-top: $space-6;
}

.chart__hi {
  color: var(--color-warning);
  font-weight: $font-weight-semibold;
}
</style>
