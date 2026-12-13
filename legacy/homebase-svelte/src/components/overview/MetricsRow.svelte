<script lang="ts">
  import { clock } from '../../lib/stores/clock.svelte';
  import { projectsStore } from '../../lib/stores/projects.svelte';
  import { tasksStore } from '../../lib/stores/tasks.svelte';
  import { weatherStore } from '../../lib/stores/weather.svelte';
  import { dayProgress, isoWeek, pad2 } from '../../lib/utils/date';

  const metrics = $derived([
    {
      label: 'Température',
      value: weatherStore.forecast
        ? `${Math.round(weatherStore.forecast.current.temperature)}°C`
        : '--',
      detail: weatherStore.condition?.label ?? 'Météo indisponible',
    },
    {
      label: 'Tâches à traiter',
      value: tasksStore.openCount,
      detail: `${tasksStore.count.doing} en cours · ${tasksStore.count.waiting} en attente`,
    },
    {
      label: 'Projets en cours',
      value: projectsStore.activeCount,
      detail: `${projectsStore.ideaCount} idées en réserve`,
    },
    {
      label: 'Semaine',
      value: `S${pad2(isoWeek(clock.now))}`,
      detail: `${Math.round(dayProgress(clock.now))} % de la journée`,
    },
  ]);
</script>

<div class="grid">
  {#each metrics as m (m.label)}
    <div class="card">
      <small>{m.label}</small>
      <div class="metric tabular">{m.value}</div>
      <small class="accent">{m.detail}</small>
    </div>
  {/each}
</div>

<style>
  .grid {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 14px;
  }
  @media (max-width: 900px) {
    .grid {
      grid-template-columns: repeat(2, 1fr);
    }
  }
  .card {
    background: var(--card);
    border: 1px solid var(--line);
    border-radius: 12px;
    padding: 18px;
    min-width: 0;
  }
  .metric {
    font-size: 32px;
    font-weight: 650;
    margin: 10px 0;
  }
</style>
