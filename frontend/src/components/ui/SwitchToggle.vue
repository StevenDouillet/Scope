<script setup lang="ts">
/** Interrupteur activé / désactivé, commandé par le parent. */
defineProps<{
  checked: boolean;
  /** Nom accessible, sans texte visible. */
  label: string;
  disabled?: boolean;
}>();

const emit = defineEmits<{ toggle: [checked: boolean] }>();
</script>

<template>
  <button
    type="button"
    role="switch"
    class="switch"
    :class="{ 'switch--on': checked }"
    :aria-checked="checked"
    :aria-label="label"
    :disabled="disabled"
    @click="emit('toggle', !checked)"
  >
    <i></i>
  </button>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.switch {
  flex-shrink: 0;
  width: 42px;
  height: 24px;
  padding: $space-3;
  border-radius: 12px;
  background: var(--input-background);
  transition: background $duration-base;

  i {
    display: block;
    width: 16px;
    height: 16px;
    border-radius: $radius-round;
    background: var(--color-text-muted);
    transition:
      transform $duration-base,
      background $duration-base;
  }

  &:focus-visible {
    outline: 2px solid var(--color-primary);
    outline-offset: 2px;
  }

  &:disabled {
    cursor: progress;
    opacity: 0.6;
  }
}

.switch--on {
  background: var(--color-primary);
  border-color: var(--color-primary);

  i {
    background: var(--color-primary-ink);
    transform: translateX(18px);
  }
}
</style>
