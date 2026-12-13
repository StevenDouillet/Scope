<script lang="ts">
  interface Props {
    label: string;
    valueText: string;
    percent: number;
  }

  let { label, valueText, percent }: Props = $props();
  const width = $derived(Math.min(100, Math.max(0, percent)));
</script>

<div class="row">
  <span>{label}</span>
  <b class="tabular">{valueText}</b>
</div>
<div
  class="bar"
  role="progressbar"
  aria-valuenow={Math.round(width)}
  aria-valuemin={0}
  aria-valuemax={100}
>
  <i style:width="{width}%"></i>
</div>

<style>
  .row {
    display: flex;
    justify-content: space-between;
    margin-top: 14px;
    color: var(--soft);
  }
  b {
    color: var(--text);
    font-weight: 600;
  }
  .bar {
    margin: 8px 0 0;
  }
</style>
