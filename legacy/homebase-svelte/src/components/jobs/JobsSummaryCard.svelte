<script lang="ts">
  import { daysSince, jobStatusLabel, needsFollowUp } from '../../lib/domain/jobs';
  import { jobsStore } from '../../lib/stores/jobs.svelte';
  import { router } from '../../lib/stores/router.svelte';
  import Card from '../ui/Card.svelte';

  const s = $derived(jobsStore.stats);
  /** Ce qui demande une action : offres, entretiens, relances. */
  const highlights = $derived(
    jobsStore.items
      .filter((j) => j.status === 'offer' || j.status === 'interview' || needsFollowUp(j))
      .sort((a, b) => a.updated - b.updated)
      .slice(0, 4),
  );
</script>

<Card
  title="Recherche d'emploi"
  subtitle="{s.sent} envoyées · {s.active} en cours · {Math.round(s.responseRate)} % de réponses"
>
  {#snippet actions()}
    <button onclick={() => router.go('emploi')}>Candidatures →</button>
  {/snippet}

  {#each highlights as job (job.id)}
    <div class="line">
      <span>
        <b>{job.company}</b>{#if job.role}<small> · {job.role}</small>{/if}
      </span>
      {#if needsFollowUp(job)}
        <span class="tag warn">Relancer · {daysSince(job.updated)} j</span>
      {:else}
        <span class="tag ok">{jobStatusLabel(job.status)}</span>
      {/if}
    </div>
  {:else}
    <p class="empty">
      {s.total ? 'Rien à relancer pour le moment.' : 'Aucune candidature suivie pour le moment.'}
    </p>
  {/each}
</Card>

<style>
  .line {
    padding: 10px 0;
    gap: 10px;
  }
  b {
    font-weight: 600;
  }
</style>
