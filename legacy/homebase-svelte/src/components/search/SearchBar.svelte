<script lang="ts">
  import { ui } from '../../lib/stores/ui.svelte';
  import { searchUrl } from '../../lib/utils/url';

  let query = $state('');
  let input = $state<HTMLInputElement>();

  $effect(() => {
    if (ui.focusSearch) input?.focus();
  });

  function submit(e: SubmitEvent) {
    e.preventDefault();
    const q = query.trim();
    if (q) location.href = searchUrl(q);
  }
</script>

<form class="toolbar" onsubmit={submit} autocomplete="off" role="search">
  <input
    bind:this={input}
    bind:value={query}
    placeholder="Rechercher sur Google ou taper une URL…  ( / )"
    aria-label="Recherche"
  />
  <button type="submit" class="primary">Rechercher</button>
</form>

<style>
  .toolbar {
    display: flex;
    gap: 10px;
    margin-bottom: 18px;
    flex-wrap: wrap;
  }
  input {
    flex: 1;
    min-width: 140px;
  }
</style>
