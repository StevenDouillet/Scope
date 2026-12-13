<script lang="ts">
  import type { HourlyPoint } from '../../lib/models';
  import { isoTime } from '../../lib/utils/date';

  interface Props {
    points: HourlyPoint[];
  }

  let { points }: Props = $props();

  let width = $state(0);
  const H = 180;
  const PAD_TOP = 18;
  const PAD_BOTTOM = 26;
  const TICKS = [0, 6, 12, 18, 24];

  const W = $derived(Math.max(300, width));
  const temps = $derived(points.map((p) => p.temperature));
  const lo = $derived(Math.min(...temps));
  const hi = $derived(Math.max(...temps));
  const hiIndex = $derived(temps.indexOf(hi));

  const x = (i: number) => (i / Math.max(1, points.length - 1)) * W;
  const y = (t: number) =>
    PAD_TOP + (1 - (t - lo) / Math.max(hi - lo, 2)) * (H - PAD_TOP - PAD_BOTTOM);

  const line = $derived(
    points
      .map((p, i) => `${i ? 'L' : 'M'}${x(i).toFixed(1)} ${y(p.temperature).toFixed(1)}`)
      .join(' '),
  );
  const area = $derived(`${line} L ${W} ${H - PAD_BOTTOM} L 0 ${H - PAD_BOTTOM} Z`);
  const tickLabel = (i: number) =>
    i === 0 ? 'Maint.' : points[i] ? `${points[i].time.slice(11, 13)}h` : '';
</script>

<div class="chart" bind:clientWidth={width}>
  <div class="head">
    <span>TEMPÉRATURE <b>°C</b> · PLUIE <b class="blue">%</b></span><span>PROCHAINES 24 H</span>
  </div>
  {#if points.length > 1 && width > 0}
    <svg viewBox="0 0 {W} {H}" role="img" aria-label="Température des prochaines 24 heures">
      <defs>
        <linearGradient id="hb-area" x1="0" x2="0" y1="0" y2="1">
          <stop offset="0" stop-color="#a58bff" stop-opacity=".32" />
          <stop offset="1" stop-color="#a58bff" stop-opacity="0" />
        </linearGradient>
        <linearGradient id="hb-line" x1="0" x2="1">
          <stop offset="0" stop-color="#a58bff" />
          <stop offset=".55" stop-color="#7cb5ff" />
          <stop offset="1" stop-color="#a58bff" />
        </linearGradient>
      </defs>
      {#each TICKS as i (i)}
        <line x1={x(i)} x2={x(i)} y1={PAD_TOP - 6} y2={H - PAD_BOTTOM} class="grid-line" />
        <text x={x(i)} y={H - 8} text-anchor={i === 0 ? 'start' : i === 24 ? 'end' : 'middle'}>
          {tickLabel(i)}
        </text>
      {/each}
      {#each points as p, i (p.time)}
        {@const bh = (p.precipitationProbability / 100) * 30}
        <rect
          x={x(i) - 3}
          y={H - PAD_BOTTOM - bh}
          width="6"
          height={bh}
          rx="1"
          fill="rgba(124,181,255,{0.15 + p.precipitationProbability / 250})"
        />
      {/each}
      <path d={area} fill="url(#hb-area)" stroke="none" />
      <path d={line} stroke="url(#hb-line)" stroke-width="2.2" />
      <circle
        cx={x(0)}
        cy={y(temps[0] ?? 0)}
        r="4.5"
        fill="#fff"
        stroke="#a58bff"
        stroke-width="2.2"
      />
      <circle cx={x(hiIndex)} cy={y(hi)} r="3.5" fill="#f4c27a" stroke="none" />
    </svg>
    <div class="foot">
      <span>Bas {Math.round(lo)}°</span>
      <span>Maintenant {Math.round(temps[0] ?? 0)}°</span>
      <span class="hi">Haut {Math.round(hi)}° · {isoTime(points[hiIndex]?.time)}</span>
    </div>
  {/if}
</div>

<style>
  .chart {
    display: flex;
    flex-direction: column;
  }
  .head {
    display: flex;
    justify-content: space-between;
    font-size: 10px;
    letter-spacing: 1.5px;
    color: var(--muted);
    margin-bottom: 8px;
  }
  .head b {
    color: var(--text);
    font-weight: 600;
  }
  .head .blue {
    color: var(--blue);
  }
  svg {
    width: 100%;
    height: auto;
    overflow: visible;
  }
  .grid-line {
    stroke: var(--line);
    stroke-dasharray: 2 4;
    stroke-width: 1;
  }
  text {
    fill: var(--muted);
    stroke: none;
    font-size: 11px;
    font-family: var(--font);
  }
  .foot {
    display: flex;
    justify-content: space-between;
    font-size: 12px;
    color: var(--muted);
    margin-top: 6px;
  }
  .hi {
    color: var(--amber);
    font-weight: 600;
  }
</style>
