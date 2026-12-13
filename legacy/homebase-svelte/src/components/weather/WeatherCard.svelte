<script lang="ts">
  import { upcomingHours } from '../../lib/services/weather.service';
  import { weatherStore, type WeatherRange } from '../../lib/stores/weather.svelte';
  import { isoTime } from '../../lib/utils/date';
  import Card from '../ui/Card.svelte';
  import Segmented from '../ui/Segmented.svelte';
  import CurrentConditions from './CurrentConditions.svelte';
  import HourlyChart from './HourlyChart.svelte';
  import RainNotice from './RainNotice.svelte';
  import WeekList from './WeekList.svelte';

  const RANGES = [
    { value: '24h', label: '24 heures' },
    { value: '7d', label: '7 jours' },
  ] as const satisfies readonly { value: WeatherRange; label: string }[];

  const subtitle = $derived.by(() => {
    const { place, forecast, status } = weatherStore;
    if (place && forecast) {
      const where = `${place.name}${place.country ? `, ${place.country}` : ''}`;
      return `${where}${place.approximate ? ' (approx.)' : ''} · mis à jour ${isoTime(forecast.current.time)}`;
    }
    return status === 'no-location' ? 'Localisation indisponible' : 'Localisation en cours…';
  });
  const hours = $derived(weatherStore.forecast ? upcomingHours(weatherStore.forecast, 25) : []);
</script>

<Card title="Météo locale" {subtitle}>
  {#snippet actions()}
    <Segmented options={RANGES} bind:value={weatherStore.range} />
  {/snippet}

  <div class="body">
    <CurrentConditions />
    <div class="box panel">
      {#if weatherStore.forecast}
        {#if weatherStore.range === '24h'}
          <HourlyChart points={hours} />
        {:else}
          <div class="head"><span>MIN / MAX · <b>PLUIE</b></span><span>7 JOURS</span></div>
          <WeekList days={weatherStore.forecast.daily} />
        {/if}
      {:else}
        <div class="empty">Aucune donnée météo pour l’instant.</div>
      {/if}
    </div>
  </div>
  <RainNotice />
</Card>

<style>
  .body {
    display: grid;
    grid-template-columns: minmax(240px, 0.9fr) 1.4fr;
    gap: 14px;
  }
  @media (max-width: 1300px) {
    .body {
      grid-template-columns: 1fr;
    }
  }
  .panel {
    min-height: 220px;
  }
  .head {
    display: flex;
    justify-content: space-between;
    font-size: 10px;
    letter-spacing: 1.5px;
    color: var(--muted);
    margin-bottom: 4px;
  }
  .head b {
    color: var(--blue);
    font-weight: 600;
  }
</style>
