<script lang="ts">
  import { shortcutsStore } from '../../lib/stores/shortcuts.svelte';
  import Card from '../ui/Card.svelte';
  import ShortcutForm from './ShortcutForm.svelte';
  import ShortcutTile from './ShortcutTile.svelte';

  let dragId: string | null = null;

  function drop(targetId: string) {
    if (dragId) shortcutsStore.move(dragId, targetId);
    dragId = null;
  }
</script>

<Card title="Raccourcis" subtitle="Alt + 1…9 pour ouvrir directement">
  {#snippet actions()}
    <button
      class:primary={shortcutsStore.editMode}
      onclick={() => (shortcutsStore.editMode = !shortcutsStore.editMode)}
    >
      {shortcutsStore.editMode ? 'Terminé' : 'Modifier'}
    </button>
  {/snippet}

  {#if shortcutsStore.formOpen}
    <ShortcutForm onclose={() => (shortcutsStore.formOpen = false)} />
  {/if}

  <div class="tiles">
    {#each shortcutsStore.items as shortcut, i (shortcut.id)}
      <ShortcutTile
        {shortcut}
        index={i}
        editing={shortcutsStore.editMode}
        onremove={(id) => shortcutsStore.remove(id)}
        ondragstart={(id) => (dragId = id)}
        ondrop={drop}
      />
    {/each}
    <button class="add" onclick={() => (shortcutsStore.formOpen = true)}>＋ Ajouter</button>
  </div>
</Card>

<style>
  .tiles {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
    gap: 14px;
  }
  .add {
    min-height: 140px;
    border-style: dashed;
    border-radius: 12px;
    background: none;
    color: var(--muted);
  }
  .add:hover {
    color: var(--accent-light);
  }
</style>
