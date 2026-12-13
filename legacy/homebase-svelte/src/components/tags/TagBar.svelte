<script lang="ts">
  import { tagsStore } from '../../lib/stores/tags.svelte';
  import TagChip from './TagChip.svelte';
</script>

{#if tagsStore.all.length}
  <div class="tagbar">
    <small>Étiquettes</small>
    {#each tagsStore.all as tag (tag.key)}
      <TagChip {tag} count={tag.count} />
    {/each}
    {#if tagsStore.active}
      <button class="clear" onclick={() => (tagsStore.active = null)}>✕ Retirer le filtre</button>
    {/if}
  </div>
{/if}

<style>
  .tagbar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-bottom: 16px;
  }
  small {
    margin-right: 4px;
  }
  .clear {
    padding: 3px 9px;
    font-size: 12px;
  }
</style>
