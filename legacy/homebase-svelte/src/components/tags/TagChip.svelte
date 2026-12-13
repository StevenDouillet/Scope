<script lang="ts">
  import { tagsStore } from '../../lib/stores/tags.svelte';

  interface Props {
    tag: { key: string; label: string; hue: number };
    count?: number;
  }

  let { tag, count }: Props = $props();
</script>

<button
  class="chip"
  class:on={tagsStore.active === tag.key}
  style:--h={tag.hue}
  title="Filtrer sur {tag.label}"
  onclick={(e) => {
    e.stopPropagation();
    tagsStore.toggle(tag.key);
  }}
>
  {tag.label}{#if count !== undefined}<span>{count}</span>{/if}
</button>

<style>
  .chip {
    font-size: 11px;
    font-weight: 600;
    padding: 3px 8px;
    border-radius: 5px;
    border: 1px solid transparent;
    background: hsl(var(--h) 45% 22%);
    color: hsl(var(--h) 85% 80%);
    line-height: 1.4;
    flex-shrink: 0;
  }
  .chip:hover,
  .chip.on {
    border-color: hsl(var(--h) 85% 70%);
  }
  span {
    margin-left: 6px;
    opacity: 0.7;
  }
</style>
