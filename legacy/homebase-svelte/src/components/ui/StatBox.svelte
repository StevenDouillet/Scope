<script lang="ts">
  interface Props {
    label: string;
    value: string | number;
    unit?: string;
  }

  let { label, value, unit }: Props = $props();
</script>

<div class="box">
  <small>{label}</small>
  <div class="value tabular">
    {value}{#if unit}<small class="unit">{unit}</small>{/if}
  </div>
</div>

<style>
  .value {
    font-size: 22px;
    font-weight: 650;
    margin-top: 6px;
  }
  .unit {
    font-size: 12px;
    font-weight: 400;
    margin-left: 4px;
  }
</style>
