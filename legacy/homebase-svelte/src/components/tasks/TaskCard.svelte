<script lang="ts">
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

  function commit() {
    if (!editing) return;
    editing = false;
    tasksStore.rename(task.id, draft);
  }

  function autofocus(node: HTMLInputElement) {
    node.focus();
    node.select();
  }
</script>

<article class="task" class:done class:prio={task.prio} class:dated={!!task.deadline && !done}>
  <div class="row">
    <input
      type="checkbox"
      checked={done}
      onchange={() => tasksStore.toggle(task.id)}
      aria-label={done ? 'Rouvrir' : 'Terminer'}
    />
    {#if editing}
      <input
        class="edit"
        bind:value={draft}
        onblur={commit}
        onkeydown={(e) => {
          if (e.key === 'Enter') commit();
          if (e.key === 'Escape') editing = false;
        }}
        use:autofocus
        maxlength="140"
      />
    {:else}
      <!-- svelte-ignore a11y_no_static_element_interactions -->
      <span
        class="txt"
        ondblclick={() => {
          draft = task.text;
          editing = true;
        }}
        title="Double-clic pour modifier"
      >
        {task.text}
      </span>
    {/if}
  </div>
  <div class="foot">
    <div class="tags">
      {#if task.deadline}<DeadlineBadge deadline={task.deadline} muted={done} />{/if}
      {#if task.prio}<span class="tag warn">Prioritaire</span>{/if}
      {#each tags as tag (tag.key)}<TagChip {tag} />{/each}
    </div>
    <div class="btns">
      <button
        class="prio-btn"
        class:on={task.prio}
        title={task.prio ? 'Retirer la priorité' : 'Marquer prioritaire'}
        aria-pressed={task.prio}
        onclick={() => tasksStore.togglePrio(task.id)}
      >
        !
      </button>
      <button
        class="edit-btn"
        aria-label="Modifier"
        title="Modifier / deadline"
        onclick={() => (ui.editing = { kind: 'task', id: task.id })}
      >
        ✎
      </button>
      <button class="del" aria-label="Supprimer" onclick={() => tasksStore.remove(task.id)}>
        ✕
      </button>
    </div>
  </div>
</article>

<style>
  .task {
    background: var(--field);
    border: 1px solid var(--line);
    border-radius: 10px;
    padding: 11px 12px;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .task:hover {
    border-color: var(--line-3);
  }
  .task.dated {
    border-color: #6b2a37;
  }
  .task.prio {
    border-left: 3px solid var(--amber);
  }
  .row {
    display: flex;
    gap: 10px;
    align-items: flex-start;
  }
  .row input[type='checkbox'] {
    margin-top: 2px;
  }
  .txt {
    flex: 1;
    font-size: 14px;
    word-break: break-word;
    cursor: text;
  }
  .done .txt {
    color: var(--muted);
    text-decoration: line-through;
  }
  .edit {
    flex: 1;
    padding: 4px 8px;
    font-size: 14px;
  }
  .foot {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 6px;
    min-height: 22px;
  }
  .tags {
    display: flex;
    flex-wrap: wrap;
    gap: 5px;
  }
  .tag {
    margin: 0;
  }
  .btns {
    display: flex;
    gap: 4px;
    opacity: 0;
    transition: opacity 0.15s;
  }
  .task:hover .btns,
  .btns:focus-within {
    opacity: 1;
  }
  .btns button {
    padding: 2px 7px;
    font-size: 11px;
    border-radius: 5px;
  }
  .prio-btn {
    font-weight: 800;
  }
  .prio-btn.on {
    background: #3a2f1c;
    color: var(--amber);
    border-color: transparent;
  }
</style>
