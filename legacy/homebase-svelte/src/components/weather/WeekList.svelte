<script lang="ts">
  import { weatherCondition } from '../../lib/domain/weather-codes';
  import type { DailyForecast } from '../../lib/models';
  import { capitalize, dayName } from '../../lib/utils/date';
  import WeatherIcon from '../ui/WeatherIcon.svelte';

  interface Props {
    days: DailyForecast[];
    detailed?: boolean;
  }

  let { days, detailed = false }: Props = $props();

  const lo = $derived(Math.min(...days.map((d) => d.min)));
  const span = $derived(Math.max(Math.max(...days.map((d) => d.max)) - lo, 1));

  function label(date: string, index: number): string {
    const d = new Date(`${date}T12:00`);
    if (detailed) {
      return index === 0
        ? "Aujourd'hui"
        : capitalize(d.toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric' }));
    }
    return index === 0 ? 'Auj.' : `${capitalize(dayName(d).slice(0, 3))}.`;
  }
</script>

<div class="week" class:detailed>
  {#each days as day, i (day.date)}
    {@const cond = weatherCondition(day.code)}
    {@const left = ((day.min - lo) / span) * 100}
    {@const right = ((day.max - lo) / span) * 100}
    <div class="row">
      <span>{label(day.date, i)}</span>
      <span class="ico">
        <WeatherIcon kind={cond.icon} size={detailed ? 24 : 20} title={cond.label} />
      </span>
      {#if detailed}<span class="cond">{cond.label}</span>{/if}
      <span class="t lo">{Math.round(day.min)}°</span>
      <div class="range">
        <i style:left="{left}%" style:width="{Math.max(right - left, 3)}%"></i>
      </div>
      <span class="t">{Math.round(day.max)}°</span>
      <span class="rain">{day.precipitationProbability}%</span>
    </div>
  {/each}
</div>

<style>
  .week {
    display: flex;
    flex-direction: column;
  }
  .row {
    display: grid;
    grid-template-columns: 56px 22px 34px 1fr 34px 42px;
    align-items: center;
    gap: 10px;
    padding: 9px 0;
    border-bottom: 1px solid var(--line);
  }
  .detailed .row {
    grid-template-columns: 130px 26px 1fr 40px minmax(120px, 2fr) 40px 52px;
    padding: 13px 0;
  }
  .row:last-child {
    border-bottom: 0;
  }
  .ico {
    color: var(--accent);
    display: flex;
  }
  .cond {
    color: var(--muted);
  }
  .t {
    font-variant-numeric: tabular-nums;
    text-align: right;
    font-weight: 600;
  }
  .lo {
    color: var(--muted);
    font-weight: 400;
  }
  .rain {
    font-size: 12px;
    color: var(--blue);
    text-align: right;
  }
  .range {
    position: relative;
    height: 6px;
    background: var(--line);
    border-radius: 9px;
  }
  .range i {
    position: absolute;
    top: 0;
    bottom: 0;
    border-radius: 9px;
    background: linear-gradient(90deg, var(--blue), var(--accent));
  }
</style>
