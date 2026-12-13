<script lang="ts">
  import PageHeader from '../components/layout/PageHeader.svelte';
  import ShortcutsCard from '../components/shortcuts/ShortcutsCard.svelte';
  import { shortcutsStore } from '../lib/stores/shortcuts.svelte';

  const description = $derived(
    `${shortcutsStore.items.length} raccourcis · glisser-déposer en mode Modifier`,
  );
</script>

<PageHeader title="Raccourcis" {description}>
  {#snippet actions()}
    <button class="primary" onclick={() => (shortcutsStore.formOpen = true)}>
      ＋ Ajouter un raccourci
    </button>
  {/snippet}
</PageHeader>
<ShortcutsCard />
