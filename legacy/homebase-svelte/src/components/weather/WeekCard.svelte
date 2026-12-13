<script lang="ts">
  import { weatherStore } from '../../lib/stores/weather.svelte';
  import Card from '../ui/Card.svelte';
  import WeekList from './WeekList.svelte';
</script>

<Card title="Prévisions sur 7 jours" subtitle="Températures min / max et risque de pluie">
  {#if weatherStore.forecast}
    <WeekList days={weatherStore.forecast.daily} detailed />
  {:else}
    <div class="empty">Aucune prévision disponible.</div>
  {/if}
</Card>
