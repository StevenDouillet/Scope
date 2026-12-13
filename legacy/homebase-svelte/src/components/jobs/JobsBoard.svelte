<script lang="ts">
  import { JOB_STATUSES } from '../../lib/domain/jobs';
  import type { JobApplication, JobStatus } from '../../lib/models';
  import { jobsStore } from '../../lib/stores/jobs.svelte';
  import Kanban from '../ui/Kanban.svelte';
  import JobCard from './JobCard.svelte';
  import JobForm from './JobForm.svelte';

  const COLORS: Record<JobStatus, string> = {
    wishlist: 'var(--muted)',
    applied: 'var(--blue)',
    interview: 'var(--accent)',
    offer: '#6fd3a0',
    rejected: '#f19aa8',
  };
  const columns = JOB_STATUSES.map((s) => ({ ...s, color: COLORS[s.value] }));
</script>

{#if jobsStore.formOpen}<JobForm />{/if}

<Kanban
  {columns}
  items={jobsStore.sorted}
  statusOf={(j: JobApplication) => j.status}
  onmove={(id, status) => jobsStore.setStatus(id, status)}
>
  {#snippet card(job)}<JobCard {job} />{/snippet}
</Kanban>
