<script lang="ts">
  import type { Snippet } from 'svelte';

  interface Props {
    title: string;
    description: string;
    actions?: Snippet;
  }

  let { title, description, actions }: Props = $props();
</script>

<div class="top">
  <div>
    <h1>{title}</h1>
    <p class="muted">{description}</p>
  </div>
  {#if actions}{@render actions()}{/if}
</div>

<style>
  .top {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 15px;
    margin-bottom: 25px;
  }
  p {
    margin: 0;
  }
  @media (max-width: 600px) {
    .top {
      align-items: flex-start;
      flex-direction: column;
    }
  }
</style>
