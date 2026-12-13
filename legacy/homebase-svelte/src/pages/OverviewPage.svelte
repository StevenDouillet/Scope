<script lang="ts">
  import JobsSummaryCard from '../components/jobs/JobsSummaryCard.svelte';
  import PageHeader from '../components/layout/PageHeader.svelte';
  import DeadlinesCard from '../components/overview/DeadlinesCard.svelte';
  import MetricsRow from '../components/overview/MetricsRow.svelte';
  import ActiveProjectsCard from '../components/projects/ActiveProjectsCard.svelte';
  import SearchBar from '../components/search/SearchBar.svelte';
  import ShortcutStrip from '../components/shortcuts/ShortcutStrip.svelte';
  import TasksCard from '../components/tasks/TasksCard.svelte';
  import WeatherCard from '../components/weather/WeatherCard.svelte';
  import { clock } from '../lib/stores/clock.svelte';
  import { settingsStore } from '../lib/stores/settings.svelte';
  import { weatherStore } from '../lib/stores/weather.svelte';
  import { greeting, isoWeek, longDate } from '../lib/utils/date';

  const now = $derived(clock.now);
  const description = $derived(
    [longDate(now), `Semaine ${isoWeek(now)}`, weatherStore.place?.name]
      .filter(Boolean)
      .join(' · '),
  );
</script>

<PageHeader title="{greeting(now)} {settingsStore.firstName}" {description} />

<ShortcutStrip />
<SearchBar />
<MetricsRow />
<DeadlinesCard />

<div class="full"><WeatherCard /></div>
<div class="split">
  <TasksCard />
  <div class="stack">
    <ActiveProjectsCard />
    <JobsSummaryCard />
  </div>
</div>

<style>
  .stack {
    display: flex;
    flex-direction: column;
    gap: 16px;
    min-width: 0;
  }
</style>
