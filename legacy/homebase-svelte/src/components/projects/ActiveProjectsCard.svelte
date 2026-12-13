<script lang="ts">
  import { projectProgress } from '../../lib/domain/projects';
  import { projectsStore } from '../../lib/stores/projects.svelte';
  import { router } from '../../lib/stores/router.svelte';
  import Card from '../ui/Card.svelte';
</script>

<Card title="Projets en cours" subtitle="{projectsStore.ideaCount} idées en réserve">
  {#snippet actions()}
    <button onclick={() => router.go('projets')}>Tous les projets →</button>
  {/snippet}

  {#each projectsStore.active as project (project.id)}
    {@const p = projectProgress(project)}
    <div class="row">
      <div class="head">
        <b>{project.text}</b>
        {#if p.total}<small class="tabular">{p.done}/{p.total}</small>{/if}
      </div>
      {#if p.total}
        <div class="bar"><i style:width="{p.percent}%"></i></div>
        {@const next = project.subtasks.find((s) => !s.done)}
        {#if next}<small>Suivant : {next.text}</small>{/if}
      {/if}
    </div>
  {:else}
    <p class="empty">
      Aucun projet en cours. Passe une idée en « En cours » depuis la page Projets.
    </p>
  {/each}
</Card>

<style>
  .row {
    padding: 11px 0;
    border-bottom: 1px solid var(--line);
  }
  .row:last-child {
    border-bottom: 0;
  }
  .head {
    display: flex;
    justify-content: space-between;
    gap: 10px;
  }
  b {
    font-weight: 600;
  }
  .bar {
    margin: 8px 0 6px;
  }
</style>
