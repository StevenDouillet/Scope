<script lang="ts" generics="T extends string">
  interface Option {
    value: T;
    label: string;
  }

  interface Props {
    options: readonly Option[];
    value: T;
    onchange?: (value: T) => void;
  }

  let { options, value = $bindable(), onchange }: Props = $props();

  function select(v: T) {
    value = v;
    onchange?.(v);
  }
</script>

<div class="seg" role="tablist">
  {#each options as option (option.value)}
    <button
      role="tab"
      aria-selected={option.value === value}
      class:on={option.value === value}
      onclick={() => select(option.value)}
    >
      {option.label}
    </button>
  {/each}
</div>

<style>
  .seg {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
  }
  button {
    padding: 6px 11px;
    font-size: 13px;
    color: var(--soft);
  }
  button.on {
    background: var(--nav-active);
    color: var(--accent-light);
    border-color: var(--accent);
  }
</style>
