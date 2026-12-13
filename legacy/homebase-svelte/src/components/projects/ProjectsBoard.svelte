<script lang="ts">
  import { PROJECT_STATUSES } from '../../lib/domain/projects';
  import type { Project, ProjectStatus } from '../../lib/models';
  import { projectsStore } from '../../lib/stores/projects.svelte';
  import Kanban from '../ui/Kanban.svelte';
  import ProjectCard from './ProjectCard.svelte';

  const COLORS: Record<ProjectStatus, string> = {
    idea: 'var(--muted)',
    active: 'var(--accent)',
    paused: 'var(--amber)',
    done: '#6fd3a0',
  };
  const columns = PROJECT_STATUSES.map((s) => ({
    ...s,
    label: { idea: 'Idées', active: 'En cours', paused: 'En pause', done: 'Finis' }[s.value],
    color: COLORS[s.value],
  }));

  let text = $state('');

  function submit(e: SubmitEvent) {
    e.preventDefault();
    projectsStore.add(text);
    text = '';
  }
</script>

<form class="toolbar" onsubmit={submit} autocomplete="off">
  <input bind:value={text} placeholder="Nouvelle idée de projet…" maxlength="140" />
  <button type="submit" class="primary">Ajouter</button>
</form>

<Kanban
  {columns}
  items={projectsStore.visible}
  statusOf={(p: Project) => p.status}
  onmove={(id, status) => projectsStore.setStatus(id, status)}
>
  {#snippet card(project)}<ProjectCard {project} />{/snippet}
</Kanban>

<style>
  .toolbar {
    display: flex;
    gap: 10px;
    margin-bottom: 18px;
  }
  input {
    flex: 1;
    min-width: 0;
  }
</style>
