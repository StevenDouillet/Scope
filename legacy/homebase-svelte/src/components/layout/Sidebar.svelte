<script lang="ts">
  import { settingsStore } from '../../lib/stores/settings.svelte';
  import { ui } from '../../lib/stores/ui.svelte';
  import NavMenu from './NavMenu.svelte';

  const collapsed = $derived(ui.sidebarCollapsed);
</script>

<aside class:collapsed>
  <div class="brand" title={settingsStore.baseName}>
    <b>◈</b><span class="name">{settingsStore.baseName}</span>
  </div>
  <NavMenu {collapsed} />
  <button
    class="toggle"
    onclick={() => ui.toggleSidebar()}
    title="{collapsed ? 'Déplier' : 'Replier'} la barre latérale (B)"
    aria-label="{collapsed ? 'Déplier' : 'Replier'} la barre latérale"
    aria-expanded={!collapsed}
  >
    <i>{collapsed ? '»' : '«'}</i><span class="name">Replier</span>
  </button>
</aside>

<style>
  aside {
    position: sticky;
    top: 0;
    height: 100vh;
    width: 242px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    background: var(--sidebar);
    border-right: 1px solid var(--line);
    padding: 24px 15px 16px;
    overflow: hidden auto;
    transition:
      width 0.2s ease,
      padding 0.2s ease;
  }
  aside.collapsed {
    width: 68px;
    padding-inline: 10px;
  }
  .brand {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 23px;
    font-weight: 800;
    letter-spacing: -1px;
    margin: 0 10px 28px;
    white-space: nowrap;
    overflow: hidden;
  }
  .brand b {
    color: var(--accent);
    flex-shrink: 0;
  }
  .collapsed .brand {
    justify-content: center;
    margin-inline: 0;
  }
  .name {
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .collapsed .name {
    display: none;
  }
  .toggle {
    margin-top: auto;
    display: flex;
    align-items: center;
    background: none;
    border-color: transparent;
    color: var(--muted);
    padding: 9px 13px;
    font-size: 13px;
  }
  .toggle:hover {
    color: var(--text);
    border-color: var(--line);
  }
  .toggle i {
    font-style: normal;
    width: 1.6em;
    text-align: left;
  }
  .collapsed .toggle {
    justify-content: center;
    padding-inline: 0;
  }
  .collapsed .toggle i {
    width: auto;
  }
  @media (max-width: 900px) {
    aside:not(.collapsed) {
      width: 185px;
    }
  }
  @media (max-width: 600px) {
    aside,
    aside.collapsed {
      position: static;
      height: auto;
      width: auto;
      padding: 12px;
      border-right: 0;
      border-bottom: 1px solid var(--line);
    }
    .brand {
      margin: 0 0 10px;
    }
    .collapsed .name {
      display: inline;
    }
    .toggle {
      display: none;
    }
  }
</style>
