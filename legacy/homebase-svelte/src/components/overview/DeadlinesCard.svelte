<script lang="ts">
  import { upcomingDeadlines, type DeadlineSource } from '../../lib/domain/deadlines';
  import { clock } from '../../lib/stores/clock.svelte';
  import { jobsStore } from '../../lib/stores/jobs.svelte';
  import { projectsStore } from '../../lib/stores/projects.svelte';
  import { tasksStore } from '../../lib/stores/tasks.svelte';
  import { ui } from '../../lib/stores/ui.svelte';
  import Card from '../ui/Card.svelte';
  import DeadlineBadge from '../ui/DeadlineBadge.svelte';

  const entries = $derived(
    upcomingDeadlines(
      { tasks: tasksStore.items, projects: projectsStore.items, jobs: jobsStore.items },
      clock.now,
    ),
  );
  const overdue = $derived(entries.filter((e) => e.days < 0).length);

  const KIND: Record<DeadlineSource, { glyph: string; label: string }> = {
    task: { glyph: '✓', label: 'Tâche' },
    project: { glyph: '◆', label: 'Projet' },
    job: { glyph: '◎', label: 'Emploi' },
  };
</script>

<div class="wrap">
  <Card
    title="Deadlines du mois"
    subtitle={entries.length
      ? `${entries.length} échéance${entries.length > 1 ? 's' : ''} à moins d'un mois${overdue ? ` · ${overdue} en retard` : ''}`
      : "Rien d'urgent dans les 30 prochains jours"}
  >
    {#if entries.length}
      <div class="list">
        {#each entries as e (e.kind + e.id)}
          <button class="item" onclick={() => (ui.editing = { kind: e.kind, id: e.id })}>
            <span class="kind" title={KIND[e.kind].label}>{KIND[e.kind].glyph}</span>
            <span class="title">{e.title}</span>
            <DeadlineBadge deadline={e.deadline} />
          </button>
        {/each}
      </div>
    {:else}
      <p class="empty">Ajoute une deadline depuis le bouton ✎ d'une carte.</p>
    {/if}
  </Card>
</div>

<style>
  .wrap {
    margin-top: 16px;
  }
  .list {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
    gap: 8px;
  }
  .item {
    display: flex;
    align-items: center;
    gap: 10px;
    text-align: left;
    padding: 9px 12px;
    background: var(--field);
    border-radius: 9px;
    min-width: 0;
  }
  .item:hover {
    border-color: #e5485d;
  }
  .kind {
    color: var(--muted);
    width: 1.2em;
    flex-shrink: 0;
  }
  .title {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
</style>
