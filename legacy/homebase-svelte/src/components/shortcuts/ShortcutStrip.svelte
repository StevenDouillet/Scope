<script lang="ts">
  import { tagHue } from '../../lib/domain/tags';
  import { faviconUrl } from '../../lib/services/favicon.service';
  import { shortcutsStore } from '../../lib/stores/shortcuts.svelte';
  import { hostOf } from '../../lib/utils/url';

  /** Favicons qui n'ont pas pu être chargés → initiale à la place. */
  let failed = $state<Record<string, boolean>>({});
</script>

{#if shortcutsStore.items.length}
  <nav class="strip" aria-label="Raccourcis">
    {#each shortcutsStore.items as s, i (s.id)}
      <a
        href={s.url}
        style:--h={tagHue(hostOf(s.url))}
        title="{s.name} · {hostOf(s.url)}{i < 9 ? ` (Alt+${i + 1})` : ''}"
      >
        <span class="ico">
          {#if failed[s.id]}
            {s.name.charAt(0).toUpperCase()}
          {:else}
            <img src={faviconUrl(s.url)} alt="" onerror={() => (failed[s.id] = true)} />
          {/if}
        </span>
        {s.name}
      </a>
    {/each}
    <a class="manage" href="#/raccourcis" title="Gérer les raccourcis">＋</a>
  </nav>
{/if}

<style>
  .strip {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 18px;
  }
  a {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    padding: 5px 11px 5px 6px;
    border-radius: 8px;
    font-size: 13px;
    font-weight: 600;
    text-decoration: none;
    background: hsl(var(--h) 40% 16%);
    border: 1px solid hsl(var(--h) 45% 26%);
    color: hsl(var(--h) 80% 84%);
    transition:
      border-color 0.15s,
      transform 0.15s;
  }
  a:hover {
    border-color: hsl(var(--h) 80% 65%);
    transform: translateY(-1px);
  }
  .ico {
    display: grid;
    place-items: center;
    width: 20px;
    height: 20px;
    border-radius: 5px;
    background: hsl(var(--h) 40% 24%);
    font-size: 11px;
    font-weight: 800;
  }
  img {
    width: 14px;
    height: 14px;
  }
  .manage {
    padding: 5px 10px;
    background: none;
    border: 1px dashed var(--line-3);
    color: var(--muted);
  }
  .manage:hover {
    color: var(--accent-light);
    border-color: var(--accent);
  }
</style>
