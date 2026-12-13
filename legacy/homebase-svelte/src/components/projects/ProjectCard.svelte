<script lang="ts">
  import { PROJECT_STATUSES, projectProgress } from '../../lib/domain/projects';
  import type { Project, ProjectStatus } from '../../lib/models';
  import { projectsStore } from '../../lib/stores/projects.svelte';
  import { tagsStore } from '../../lib/stores/tags.svelte';
  import { ui } from '../../lib/stores/ui.svelte';
  import TagChip from '../tags/TagChip.svelte';
  import DeadlineBadge from '../ui/DeadlineBadge.svelte';

  interface Props {
    project: Project;
  }

  let { project }: Props = $props();

  const progress = $derived(projectProgress(project));
  const tags = $derived(tagsStore.of(project.text));

  /** Élément en cours d'édition : 'title' ou id de sous-tâche. */
  let editing = $state<string | null>(null);
  let draft = $state('');
  let newSub = $state('');
  let open = $state(false);

  function startEdit(target: string, text: string) {
    draft = text;
    editing = target;
  }

  function commit() {
    if (!editing) return;
    if (editing === 'title') projectsStore.rename(project.id, draft);
    else projectsStore.renameSubtask(project.id, editing, draft);
    editing = null;
  }

  function onKey(e: KeyboardEvent) {
    if (e.key === 'Enter') commit();
    if (e.key === 'Escape') editing = null;
  }

  function addSub(e: SubmitEvent) {
    e.preventDefault();
    projectsStore.addSubtask(project.id, newSub);
    newSub = '';
  }

  function autofocus(node: HTMLInputElement) {
    node.focus();
    node.select();
  }
</script>

<article class="project {project.status}">
  <div class="top">
    <select
      class="status"
      value={project.status}
      aria-label="Statut du projet"
      onchange={(e) => projectsStore.setStatus(project.id, e.currentTarget.value as ProjectStatus)}
    >
      {#each PROJECT_STATUSES as s (s.value)}<option value={s.value}>{s.label}</option>{/each}
    </select>
    <span class="tools">
      <button
        class="edit-btn"
        aria-label="Modifier"
        title="Modifier / deadline"
        onclick={() => (ui.editing = { kind: 'project', id: project.id })}
      >
        ✎
      </button>
      <button
        class="del"
        aria-label="Supprimer le projet"
        onclick={() => {
          if (confirm(`Supprimer « ${project.text} » et ses sous-tâches ?`))
            projectsStore.remove(project.id);
        }}
      >
        ✕
      </button>
    </span>
  </div>

  {#if editing === 'title'}
    <input
      class="edit title-edit"
      bind:value={draft}
      onblur={commit}
      onkeydown={onKey}
      use:autofocus
    />
  {:else}
    <h3 ondblclick={() => startEdit('title', project.text)} title="Double-clic pour modifier">
      {project.text}
    </h3>
  {/if}

  {#if tags.length || project.deadline}
    <div class="tags">
      {#if project.deadline}
        <DeadlineBadge deadline={project.deadline} muted={project.status === 'done'} />
      {/if}
      {#each tags as tag (tag.key)}<TagChip {tag} />{/each}
    </div>
  {/if}

  {#if progress.total}
    <div class="prog">
      <div class="bar"><i style:width="{progress.percent}%"></i></div>
      <small class="tabular">{progress.done}/{progress.total}</small>
    </div>
  {/if}

  {#if open || progress.total}
    <ul>
      {#each project.subtasks as sub (sub.id)}
        <li class:done={sub.done}>
          <input
            type="checkbox"
            class="check"
            checked={sub.done}
            onchange={() => projectsStore.toggleSubtask(project.id, sub.id)}
            aria-label={sub.done ? 'Rouvrir' : 'Terminer'}
          />
          {#if editing === sub.id}
            <input
              class="edit"
              bind:value={draft}
              onblur={commit}
              onkeydown={onKey}
              use:autofocus
            />
          {:else}
            <!-- svelte-ignore a11y_no_static_element_interactions -->
            <span ondblclick={() => startEdit(sub.id, sub.text)}>{sub.text}</span>
          {/if}
          <button
            class="sub-del"
            aria-label="Supprimer la sous-tâche"
            onclick={() => projectsStore.removeSubtask(project.id, sub.id)}
          >
            ✕
          </button>
        </li>
      {/each}
    </ul>
    <form onsubmit={addSub}>
      <input bind:value={newSub} placeholder="＋ Sous-tâche…" maxlength="120" />
    </form>
  {:else}
    <button class="add-sub" onclick={() => (open = true)}>＋ Ajouter des étapes</button>
  {/if}
</article>

<style>
  .project {
    background: var(--field);
    border: 1px solid var(--line);
    border-radius: 12px;
    padding: 14px 16px;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .project.active {
    border-color: #4a3f80;
  }
  .project.done h3 {
    color: var(--muted);
    text-decoration: line-through;
  }
  .project.paused {
    opacity: 0.75;
  }
  .top {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
  .status {
    width: auto;
    padding: 3px 24px 3px 8px;
    font-size: 11px;
    font-weight: 600;
    border-radius: 5px;
    background-color: var(--tag);
    color: var(--tag-text);
    border-color: transparent;
    cursor: pointer;
  }
  .active .status {
    background-color: var(--accent-bg);
    color: var(--accent-tag);
  }
  .paused .status {
    background-color: #3a2f1c;
    color: var(--amber);
  }
  h3 {
    margin: 0;
    font-size: 15px;
    word-break: break-word;
    cursor: text;
  }
  .tags {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
  }
  .prog {
    display: flex;
    align-items: center;
    gap: 10px;
  }
  .prog .bar {
    flex: 1;
    margin: 0;
  }
  ul {
    list-style: none;
    margin: 0;
    padding: 0;
  }
  li {
    display: flex;
    align-items: center;
    gap: 9px;
    padding: 5px 0;
    font-size: 13px;
    color: var(--soft);
  }
  li span {
    flex: 1;
    cursor: text;
    word-break: break-word;
  }
  li.done span {
    color: var(--muted);
    text-decoration: line-through;
  }
  .check {
    width: 15px;
    height: 15px;
  }
  .edit {
    flex: 1;
    padding: 4px 8px;
    font-size: 13px;
  }
  .title-edit {
    font-weight: 650;
  }
  form input {
    padding: 6px 10px;
    font-size: 13px;
    background: transparent;
    border-style: dashed;
  }
  .del,
  .sub-del {
    padding: 2px 7px;
    font-size: 11px;
    opacity: 0;
  }
  .tools {
    display: flex;
    gap: 4px;
  }
  .edit-btn {
    padding: 2px 7px;
    font-size: 11px;
    opacity: 0;
  }
  .project:hover .edit-btn,
  .project:hover .del,
  li:hover .sub-del,
  .del:focus-visible,
  .sub-del:focus-visible {
    opacity: 1;
  }
  .add-sub {
    align-self: flex-start;
    padding: 4px 9px;
    font-size: 12px;
    background: none;
    border-style: dashed;
    color: var(--muted);
  }
</style>
