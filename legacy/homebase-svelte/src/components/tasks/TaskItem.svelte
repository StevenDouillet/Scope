<script lang="ts">
  import { nextTaskStatus, taskStatusLabel } from '../../lib/domain/tasks';
  import type { Task } from '../../lib/models';
  import { tagsStore } from '../../lib/stores/tags.svelte';
  import { tasksStore } from '../../lib/stores/tasks.svelte';
  import { ui } from '../../lib/stores/ui.svelte';
  import TagChip from '../tags/TagChip.svelte';
  import DeadlineBadge from '../ui/DeadlineBadge.svelte';

  interface Props {
    task: Task;
  }

  let { task }: Props = $props();

  let editing = $state(false);
  let draft = $state('');
  const done = $derived(task.status === 'done');
  const tags = $derived(tagsStore.of(task.text));

  function startEdit() {
    draft = task.text;
    editing = true;
  }

  function commit() {
    if (!editing) return;
    editing = false;
    tasksStore.rename(task.id, draft);
  }

  function onKey(e: KeyboardEvent) {
    if (e.key === 'Enter') commit();
    if (e.key === 'Escape') editing = false;
  }

  function autofocus(node: HTMLInputElement) {
    node.focus();
    node.select();
  }
</script>

<li class="line" class:done>
  <div class="main">
    <input
      type="checkbox"
      class="check"
      checked={done}
      onchange={() => tasksStore.toggle(task.id)}
      aria-label={done ? 'Rouvrir' : 'Terminer'}
    />
    {#if editing}
      <input
        class="edit"
        bind:value={draft}
        onblur={commit}
        onkeydown={onKey}
        use:autofocus
        maxlength="140"
      />
    {:else}
      <!-- svelte-ignore a11y_no_static_element_interactions -->
      <span class="txt" ondblclick={startEdit} title="Double-clic pour modifier">{task.text}</span>
      {#each tags as tag (tag.key)}<TagChip {tag} />{/each}
    {/if}
  </div>
  <div class="side">
    {#if task.deadline}<DeadlineBadge deadline={task.deadline} muted={done} />{/if}
    <button
      class="prio"
      class:on={task.prio}
      title={task.prio ? 'Retirer la priorité' : 'Marquer prioritaire'}
      aria-pressed={task.prio}
      onclick={() => tasksStore.togglePrio(task.id)}
    >
      !
    </button>
    {#if !done}
      <button
        class="status {task.status}"
        title="Changer le statut"
        onclick={() => tasksStore.setStatus(task.id, nextTaskStatus(task.status))}
      >
        {taskStatusLabel(task.status)}
      </button>
    {/if}
    <button
      class="edit-btn"
      aria-label="Modifier"
      title="Modifier / deadline"
      onclick={() => (ui.editing = { kind: 'task', id: task.id })}
    >
      ✎
    </button>
    <button class="del" aria-label="Supprimer" onclick={() => tasksStore.remove(task.id)}>✕</button>
  </div>
</li>

<style>
  .line {
    padding: 10px 0;
    gap: 10px;
  }
  .main {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px 10px;
    flex: 1;
    min-width: 0;
  }
  .txt {
    word-break: break-word;
    cursor: text;
  }
  .done .txt {
    color: var(--muted);
    text-decoration: line-through;
  }
  .edit {
    flex: 1;
    padding: 5px 8px;
  }
  .side {
    display: flex;
    align-items: center;
    gap: 6px;
    flex-shrink: 0;
  }
  .side button {
    padding: 3px 8px;
    font-size: 11px;
    border-radius: 5px;
  }
  .status {
    min-width: 76px;
    font-weight: 600;
    border-color: transparent;
  }
  .status.todo {
    background: var(--tag);
    color: var(--tag-text);
  }
  .status.doing {
    background: var(--accent-bg);
    color: var(--accent-tag);
  }
  .status.waiting {
    background: #1d3049;
    color: var(--blue);
  }
  .status:hover {
    border-color: var(--accent);
  }
  .prio {
    font-weight: 800;
    color: var(--muted);
    background: none;
    border-color: transparent;
    opacity: 0;
  }
  .prio.on {
    opacity: 1;
    background: #3a2f1c;
    color: var(--amber);
  }
  .del {
    opacity: 0;
  }
  .edit-btn {
    opacity: 0;
  }
  .line:hover .edit-btn,
  .line:hover .del,
  .line:hover .prio,
  .del:focus-visible,
  .prio:focus-visible {
    opacity: 1;
  }
</style>
