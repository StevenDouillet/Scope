<script lang="ts">
  import { onMount, type Component } from 'svelte';
  import EditDialog from '../../components/edit/EditDialog.svelte';
  import Sidebar from '../../components/layout/Sidebar.svelte';
  import Toast from '../../components/ui/Toast.svelte';
  import type { PageId } from '../../lib/models';
  import { SYNC_KEYS } from '../../lib/services/storage-keys';
  import { syncStorage } from '../../lib/services/sync-storage.service';
  import { clock } from '../../lib/stores/clock.svelte';
  import { jobsStore } from '../../lib/stores/jobs.svelte';
  import { projectsStore } from '../../lib/stores/projects.svelte';
  import { router } from '../../lib/stores/router.svelte';
  import { settingsStore } from '../../lib/stores/settings.svelte';
  import { shortcutsStore } from '../../lib/stores/shortcuts.svelte';
  import { tagsStore } from '../../lib/stores/tags.svelte';
  import { tasksStore } from '../../lib/stores/tasks.svelte';
  import { ui } from '../../lib/stores/ui.svelte';
  import { weatherStore } from '../../lib/stores/weather.svelte';
  import JobsPage from '../../pages/JobsPage.svelte';
  import ProjectsPage from '../../pages/ProjectsPage.svelte';
  import OverviewPage from '../../pages/OverviewPage.svelte';
  import ShortcutsPage from '../../pages/ShortcutsPage.svelte';
  import TasksPage from '../../pages/TasksPage.svelte';
  import WeatherPage from '../../pages/WeatherPage.svelte';

  const PAGE_COMPONENTS: Record<PageId, Component> = {
    overview: OverviewPage,
    meteo: WeatherPage,
    taches: TasksPage,
    projets: ProjectsPage,
    emploi: JobsPage,
    raccourcis: ShortcutsPage,
  };

  const Page = $derived(PAGE_COMPONENTS[router.page]);
  let ready = $state(false);

  // Étiquettes calculées sur l'ensemble tâches + projets.
  tagsStore.sources = () => [
    ...tasksStore.items.map((t) => t.text),
    ...projectsStore.items.map((p) => p.text),
  ];

  // Le filtre d'étiquette ne suit pas d'une page à l'autre.
  $effect(() => {
    void router.page;
    tagsStore.active = null;
  });

  $effect(() => {
    document.title = `${settingsStore.value.baseName} — Nouvel onglet`;
  });

  onMount(() => {
    const stopClock = clock.start();

    Promise.all([
      settingsStore.load(),
      tasksStore.load(),
      projectsStore.load(),
      jobsStore.load(),
      shortcutsStore.load(),
    ]).then(() => (ready = true));
    void weatherStore.load();

    // Modifications faites depuis un autre onglet ou un autre PC.
    const stopSync = syncStorage.onChange(Object.values(SYNC_KEYS), (key) => {
      if (key === SYNC_KEYS.tasks) void tasksStore.refresh();
      if (key === SYNC_KEYS.projects) void projectsStore.refresh();
      if (key === SYNC_KEYS.jobs) void jobsStore.refresh();
      if (key === SYNC_KEYS.shortcuts) void shortcutsStore.refresh();
      if (key === SYNC_KEYS.settings) void settingsStore.load();
    });

    // Ne pas perdre une écriture en attente si l'onglet se ferme.
    const flush = () => {
      tasksStore.save.flush();
      projectsStore.save.flush();
      jobsStore.save.flush();
      shortcutsStore.save.flush();
    };
    window.addEventListener('pagehide', flush);

    return () => {
      stopClock();
      stopSync();
      window.removeEventListener('pagehide', flush);
    };
  });

  function onKeydown(e: KeyboardEvent) {
    const el = document.activeElement as HTMLElement | null;
    const typing =
      !!el && (['INPUT', 'TEXTAREA', 'SELECT'].includes(el.tagName) || el.isContentEditable);

    if (e.altKey && /^[1-9]$/.test(e.key)) {
      const target = shortcutsStore.items[Number(e.key) - 1];
      if (target) {
        e.preventDefault();
        location.href = target.url;
      }
      return;
    }
    if (typing || ui.editing || e.ctrlKey || e.metaKey) return;

    if (e.key.toLowerCase() === 'b') {
      e.preventDefault();
      ui.toggleSidebar();
    } else if (e.key === '/') {
      e.preventDefault();
      router.go('overview');
      requestAnimationFrame(() => ui.focusSearch++);
    } else if (e.key.toLowerCase() === 't') {
      e.preventDefault();
      if (router.page !== 'overview' && router.page !== 'taches') router.go('taches');
      requestAnimationFrame(() => ui.focusTaskInput++);
    }
  }
</script>

<svelte:window onkeydown={onKeydown} />

<div class="shell">
  <Sidebar />
  <main>
    <div class="content">
      {#if ready}
        {#key router.page}
          <div class="page"><Page /></div>
        {/key}
      {/if}
    </div>
  </main>
</div>
<EditDialog />
<Toast />

<style>
  .shell {
    display: flex;
    min-height: 100vh;
  }
  main {
    flex: 1;
    min-width: 0;
  }
  .content {
    padding: 30px;
    max-width: 1600px;
    margin: auto;
  }
  .page {
    animation: pagein 0.25s ease;
  }
  @keyframes pagein {
    from {
      opacity: 0;
      transform: translateY(4px);
    }
  }
  @media (max-width: 600px) {
    .shell {
      flex-direction: column;
    }
    .content {
      padding: 16px;
    }
  }
</style>
