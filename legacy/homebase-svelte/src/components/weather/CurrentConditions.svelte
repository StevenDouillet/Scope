<script lang="ts">
  import { weatherStore } from '../../lib/stores/weather.svelte';
  import StatBox from '../ui/StatBox.svelte';
  import WeatherIcon from '../ui/WeatherIcon.svelte';

  const current = $derived(weatherStore.forecast?.current);
  const today = $derived(weatherStore.today);
  const round = (n: number | undefined) => (n === undefined ? '--' : Math.round(n));
</script>

<div class="now">
  <div class="box hero">
    <div class="icon"><WeatherIcon kind={weatherStore.condition?.icon ?? 'cloud'} size={48} /></div>
    <div>
      <small>{weatherStore.condition?.label ?? '—'}</small>
      <div class="metric tabular">{round(current?.temperature)}<small>°C</small></div>
      <small>
        {#if today}min {round(today.min)}° · max {round(today.max)}°{:else}min — · max —{/if}
      </small>
    </div>
  </div>
  <div class="stats">
    <StatBox label="Ressenti" value={round(current?.apparentTemperature)} unit="°" />
    <StatBox label="Humidité" value={round(current?.humidity)} unit="%" />
    <StatBox label="Vent" value={round(current?.windSpeed)} unit="km/h" />
    <StatBox label="Pluie" value={today?.precipitationProbability ?? '--'} unit="%" />
  </div>
</div>

<style>
  .now {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }
  .hero {
    display: flex;
    align-items: center;
    gap: 18px;
    padding: 18px;
  }
  .icon {
    color: var(--accent);
    display: flex;
  }
  .metric {
    font-size: 38px;
    font-weight: 650;
    letter-spacing: -1px;
    margin: 4px 0;
  }
  .metric small {
    font-size: 13px;
    font-weight: 400;
    margin-left: 4px;
    letter-spacing: 0;
  }
  .stats {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
  }
</style>
