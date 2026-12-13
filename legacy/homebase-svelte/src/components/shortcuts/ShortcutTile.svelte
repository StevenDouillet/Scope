<script lang="ts">
  import type { Shortcut } from '../../lib/models';
  import { faviconUrl } from '../../lib/services/favicon.service';
  import { pad2 } from '../../lib/utils/date';
  import { hostOf } from '../../lib/utils/url';

  interface Props {
    shortcut: Shortcut;
    index: number;
    editing: boolean;
    onremove: (id: string) => void;
    ondragstart: (id: string) => void;
    ondrop: (id: string) => void;
  }

  let { shortcut, index, editing, onremove, ondragstart, ondrop }: Props = $props();

  let iconFailed = $state(false);
  let dragging = $state(false);
  const initials = $derived(
    shortcut.name
      .split(/\s+/)
      .map((w) => w[0] ?? '')
      .slice(0, 2)
      .join('')
      .toUpperCase() || '?',
  );
</script>

<a
  class="tile"
  class:editing
  class:dragging
  href={shortcut.url}
  draggable={editing}
  onclick={(e) => editing && e.preventDefault()}
  ondragstart={() => {
    dragging = true;
    ondragstart(shortcut.id);
  }}
  ondragend={() => (dragging = false)}
  ondragover={(e) => editing && e.preventDefault()}
  ondrop={(e) => {
    e.preventDefault();
    ondrop(shortcut.id);
  }}
>
  <div class="top">
    <div class="avatar">
      {#if iconFailed}
        {initials}
      {:else}
        <img src={faviconUrl(shortcut.url)} alt="" onerror={() => (iconFailed = true)} />
      {/if}
    </div>
    {#if editing}
      <button
        class="rm"
        aria-label="Supprimer {shortcut.name}"
        onclick={(e) => {
          e.preventDefault();
          onremove(shortcut.id);
        }}
      >
        ✕
      </button>
    {:else}
      <span class="tag">{pad2(index + 1)}</span>
    {/if}
  </div>
  <h3>{shortcut.name}</h3>
  <small class="host">{hostOf(shortcut.url)}</small>
  <small class="go">{editing ? 'Glisser pour déplacer' : 'Ouvrir →'}</small>
</a>

<style>
  .tile {
    display: block;
    padding: 16px;
    background: var(--field);
    border: 1px solid var(--line);
    border-radius: 12px;
    color: var(--text);
    text-decoration: none;
    min-width: 0;
  }
  .tile:hover {
    border-color: var(--accent);
  }
  .editing {
    cursor: grab;
    border-style: dashed;
  }
  .dragging {
    opacity: 0.4;
  }
  .top {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
  }
  .avatar {
    display: inline-grid;
    place-items: center;
    width: 37px;
    height: 37px;
    background: var(--avatar);
    color: var(--avatar-text);
    border-radius: 10px;
    font-weight: 700;
    margin-bottom: 13px;
  }
  img {
    width: 18px;
    height: 18px;
  }
  .tag {
    margin: 0;
  }
  h3 {
    margin: 0 0 2px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  small {
    display: block;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .go {
    margin-top: 10px;
  }
  .tile:hover .go {
    color: var(--accent-light);
  }
  .rm {
    padding: 4px 8px;
    font-size: 12px;
  }
</style>
