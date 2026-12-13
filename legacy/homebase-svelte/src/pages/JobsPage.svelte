<script lang="ts">
  import JobsBoard from '../components/jobs/JobsBoard.svelte';
  import JobStats from '../components/jobs/JobStats.svelte';
  import PageHeader from '../components/layout/PageHeader.svelte';
  import { jobsStore } from '../lib/stores/jobs.svelte';
</script>

<PageHeader
  title="Recherche d'emploi"
  description="Glisse une candidature d'étape en étape · relance conseillée après 7 jours sans nouvelles"
>
  {#snippet actions()}
    <button class="primary" onclick={() => (jobsStore.formOpen = true)}>
      ＋ Nouvelle candidature
    </button>
  {/snippet}
</PageHeader>

<JobStats />
<JobsBoard />
