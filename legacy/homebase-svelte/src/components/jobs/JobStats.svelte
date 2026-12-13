<script lang="ts">
  import { jobsStore } from '../../lib/stores/jobs.svelte';

  const s = $derived(jobsStore.stats);
  const metrics = $derived([
    { label: 'Candidatures envoyées', value: s.sent, detail: `${s.total - s.sent} à postuler` },
    { label: 'En cours', value: s.active, detail: `${s.interviews} en entretien` },
    {
      label: 'Taux de réponse',
      value: `${Math.round(s.responseRate)} %`,
      detail: `${s.offers} offre${s.offers > 1 ? 's' : ''}`,
    },
    {
      label: 'À relancer',
      value: s.followUps,
      detail: s.followUps ? 'Sans nouvelles depuis 7 j+' : 'Rien en retard',
      warn: s.followUps > 0,
    },
  ]);
</script>

<div class="grid">
  {#each metrics as m (m.label)}
    <div class="card">
      <small>{m.label}</small>
      <div class="metric tabular" class:warn={m.warn}>{m.value}</div>
      <small class="accent">{m.detail}</small>
    </div>
  {/each}
</div>

<style>
  .grid {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 14px;
    margin-bottom: 16px;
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
  .metric.warn {
    color: var(--amber);
  }
</style>
