<script lang="ts">
  import { tasksStore } from '../../lib/stores/tasks.svelte';
  import { ui } from '../../lib/stores/ui.svelte';

  let text = $state('');
  let prio = $state(false);
  let input = $state<HTMLInputElement>();

  $effect(() => {
    if (ui.focusTaskInput) input?.focus();
  });

  function submit(e: SubmitEvent) {
    e.preventDefault();
    if (!text.trim()) return;
    tasksStore.add(text, prio);
    text = '';
    prio = false;
  }
</script>

<form class="toolbar" onsubmit={submit} autocomplete="off">
  <input bind:this={input} bind:value={text} placeholder="Nouvelle tâche…" maxlength="140" />
  <button
    type="button"
    class:on={prio}
    title="Prioritaire"
    aria-pressed={prio}
    onclick={() => (prio = !prio)}
  >
    !
  </button>
  <button type="submit" class="primary">Ajouter</button>
</form>

<style>
  .toolbar {
    display: flex;
    gap: 10px;
    margin-bottom: 8px;
  }
  input {
    flex: 1;
    min-width: 0;
  }
  .on {
    background: #3a2f1c;
    border-color: var(--amber);
    color: var(--amber);
    font-weight: 700;
  }
</style>
