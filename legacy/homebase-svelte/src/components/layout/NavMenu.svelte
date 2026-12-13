<script lang="ts">
  import type { PageId } from '../../lib/models';
  import { jobsStore } from '../../lib/stores/jobs.svelte';
  import { PAGES, router } from '../../lib/stores/router.svelte';
  import { tasksStore } from '../../lib/stores/tasks.svelte';

  interface Props {
    collapsed?: boolean;
  }

  let { collapsed = false }: Props = $props();

  const ITEMS: { page: PageId; glyph: string }[] = [
    { page: 'overview', glyph: '▦' },
    { page: 'meteo', glyph: '◐' },
    { page: 'taches', glyph: '✓' },
    { page: 'projets', glyph: '◆' },
    { page: 'emploi', glyph: '◎' },
    { page: 'raccourcis', glyph: '◇' },
  ];
</script>

<nav class:collapsed>
  <small class="section">ESPACE</small>
  {#each ITEMS as item (item.page)}
    <a
      href={PAGES[item.page].hash}
      class:active={router.page === item.page}
      aria-current={router.page === item.page ? 'page' : undefined}
      aria-label={PAGES[item.page].label}
      title={collapsed ? PAGES[item.page].label : undefined}
    >
      <i>{item.glyph}</i><span class="label">{PAGES[item.page].label}</span>
      {#if item.page === 'taches' && tasksStore.openCount}
        <span class="count">{tasksStore.openCount}</span>
      {/if}
      {#if item.page === 'emploi' && jobsStore.stats.followUps}
        <span class="count warn" title="Candidatures à relancer">{jobsStore.stats.followUps}</span>
      {/if}
    </a>
  {/each}
</nav>

<style>
  a {
    position: relative;
    display: flex;
    align-items: center;
    border-radius: 8px;
    padding: 9px 13px;
    margin: 3px 0;
    color: var(--soft);
    text-decoration: none;
    white-space: nowrap;
  }
  a:hover {
    color: var(--text);
  }
  .active {
    background: var(--nav-active);
    color: var(--accent-light);
  }
  i {
    font-style: normal;
    display: inline-block;
    width: 1.6em;
    flex-shrink: 0;
  }
  .label {
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .section {
    display: block;
    margin: 0 12px 8px;
    font-size: 10px;
    letter-spacing: 1.5px;
  }
  .count {
    margin-left: auto;
    font-size: 11px;
    padding: 1px 7px;
    border-radius: 5px;
    background: var(--accent-bg);
    color: var(--accent-tag);
  }
  .count.warn {
    background: #3a2f1c;
    color: var(--amber);
  }

  /* Repliée : icônes centrées, compteurs en petite pastille. */
  .collapsed .section,
  .collapsed .label {
    display: none;
  }
  .collapsed a {
    justify-content: center;
    padding-inline: 0;
  }
  .collapsed i {
    width: auto;
  }
  .collapsed .count {
    position: absolute;
    top: 2px;
    right: 4px;
    margin: 0;
    padding: 0 4px;
    font-size: 9px;
    line-height: 14px;
    min-width: 14px;
    text-align: center;
  }
  .collapsed .count.warn {
    top: auto;
    bottom: 2px;
  }

  @media (max-width: 600px) {
    nav,
    nav.collapsed {
      display: flex;
      overflow: auto;
    }
    .section,
    .collapsed .section {
      display: none;
    }
    a,
    .collapsed a {
      gap: 8px;
      padding: 9px 13px;
    }
    .collapsed .label {
      display: inline;
    }
  }
</style>
