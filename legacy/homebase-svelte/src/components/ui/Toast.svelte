<script lang="ts">
  import { ui } from '../../lib/stores/ui.svelte';
</script>

{#if ui.toast}
  <div class="toast" role="status">{ui.toast}</div>
{/if}

<style>
  .toast {
    position: fixed;
    bottom: 22px;
    right: 22px;
    background: var(--toast);
    padding: 15px;
    border-radius: 9px;
    z-index: 10;
  }
</style>
