<script lang="ts">
  import { shortcutsStore } from '../../lib/stores/shortcuts.svelte';
  import { ui } from '../../lib/stores/ui.svelte';

  interface Props {
    onclose: () => void;
  }

  let { onclose }: Props = $props();

  let name = $state('');
  let url = $state('');

  function submit(e: SubmitEvent) {
    e.preventDefault();
    if (!name.trim() || !url.trim()) return;
    shortcutsStore.add({ name, url });
    ui.notify(`Raccourci « ${name.trim()} » ajouté`);
    onclose();
  }

  function autofocus(node: HTMLInputElement) {
    node.focus();
  }
</script>

<form class="toolbar" onsubmit={submit} autocomplete="off">
  <input bind:value={name} placeholder="Nom" required maxlength="30" use:autofocus />
  <input bind:value={url} placeholder="https://…" required />
  <button type="submit" class="primary">Enregistrer</button>
  <button type="button" onclick={onclose}>Annuler</button>
</form>

<style>
  .toolbar {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
    margin-bottom: 18px;
  }
  input {
    flex: 1 1 160px;
  }
</style>
