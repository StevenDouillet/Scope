<script setup lang="ts">
import { computed } from 'vue';
import { t } from '@/i18n';
import { daysUntil, deadlineFullDate, deadlineLabel } from '@/utils/deadlines';

const props = withDefaults(
  defineProps<{
    /** Échéance `AAAA-MM-JJ`. */
    deadline: string;
    /** Élément terminé : l'échéance n'est plus une alerte (barrée, grisée). */
    muted?: boolean;
    /** Date de référence (tests). */
    now?: Date;
  }>(),
  { muted: false, now: () => new Date() },
);

const days = computed(() => daysUntil(props.deadline, props.now));
const label = computed(() => deadlineLabel(props.deadline, props.now));
const overdue = computed(() => days.value !== null && days.value < 0);
</script>

<template>
  <span
    class="deadline"
    :class="{ 'deadline--overdue': overdue, 'deadline--muted': muted }"
    :title="t('deadline.tooltip', { date: deadlineFullDate(deadline) })"
  >
    <svg viewBox="0 0 16 16" aria-hidden="true">
      <circle cx="8" cy="9" r="5.5" />
      <path d="M8 6v3.2l2 1.3M6 1.5h4" />
    </svg>
    {{ label }}
  </span>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.deadline {
  display: inline-flex;
  align-items: center;
  gap: $space-4 + 1;
  font-size: $font-size-11;
  font-weight: $font-weight-semibold;
  padding: $space-3 $space-7;
  border-radius: $radius-xs;
  background: var(--color-danger-subtle);
  color: var(--color-danger-text);
  border: $border-width solid var(--color-danger-border);
  white-space: nowrap;
  flex-shrink: 0;

  svg {
    width: $icon-size-small;
    height: $icon-size-small;
    fill: none;
    stroke: currentColor;
    stroke-width: 1.6;
    stroke-linecap: round;
  }
}

.deadline--overdue {
  background: var(--color-danger);
  border-color: var(--color-danger);
  color: var(--color-on-danger);
}

.deadline--muted {
  background: var(--tag-background);
  border-color: transparent;
  color: var(--color-text-muted);
  text-decoration: line-through;
}
</style>
