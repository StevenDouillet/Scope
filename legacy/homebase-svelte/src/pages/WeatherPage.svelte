<script lang="ts">
  import PageHeader from '../components/layout/PageHeader.svelte';
  import WeatherCard from '../components/weather/WeatherCard.svelte';
  import WeekCard from '../components/weather/WeekCard.svelte';
  import { clock } from '../lib/stores/clock.svelte';
  import { weatherStore } from '../lib/stores/weather.svelte';
  import { longDate } from '../lib/utils/date';

  const title = $derived(weatherStore.place ? `Météo · ${weatherStore.place.name}` : 'Météo');
  const description = $derived.by(() => {
    const { forecast, condition } = weatherStore;
    const date = longDate(clock.now);
    return forecast && condition
      ? `${condition.label} · ${Math.round(forecast.current.temperature)}°C · ${date}`
      : date;
  });
</script>

<PageHeader {title} {description} />
<WeatherCard />
<div class="full"><WeekCard /></div>
