<script setup lang="ts">
import { computed } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import { t, tn, type MessageKey } from '@/i18n';
import DeadlineBadge from '@/components/ui/DeadlineBadge.vue';
import type { UpcomingDeadline, WorkItemType } from '@/services/api/workItemsApi';

/** Échéances telles que renvoyées par le serveur (déjà filtrées et triées). */
const props = defineProps<{ entries: readonly UpcomingDeadline[] }>();

const emit = defineEmits<{
  /** Clic sur une échéance : ouvrir la fenêtre d'édition de l'élément. */
  open: [type: WorkItemType, id: string];
}>();

const KIND: Record<WorkItemType, { glyph: string; label: MessageKey }> = {
  TASK: { glyph: '✓', label: 'dashboard.kind.task' },
  PROJECT: { glyph: '◆', label: 'dashboard.kind.project' },
  JOB_APPLICATION: { glyph: '◎', label: 'dashboard.kind.job' },
};

const subtitle = computed(() => {
  const count = props.entries.length;
  if (!count) return t('dashboard.deadlines.none');
  const overdue = props.entries.filter((entry) => entry.days < 0).length;
  const total = tn('dashboard.deadlines.count', count);
  return overdue ? t('dashboard.deadlines.withOverdue', { total, overdue }) : total;
});
</script>

<template>
  <div class="deadlines">
    <AppCard :title="t('dashboard.deadlines.title')" :subtitle="subtitle">
      <div v-if="entries.length" class="deadlines__list">
        <button
          v-for="entry in entries"
          :key="entry.type + entry.id"
          type="button"
          class="deadlines__item"
          @click="emit('open', entry.type, entry.id)"
        >
          <span class="deadlines__kind" :title="t(KIND[entry.type].label)">{{
            KIND[entry.type].glyph
          }}</span>
          <span class="deadlines__title">{{ entry.title }}</span>
          <DeadlineBadge :deadline="entry.deadline" />
        </button>
      </div>
      <p v-else class="empty">{{ t('dashboard.deadlines.empty') }}</p>
    </AppCard>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.deadlines {
  margin-top: $space-16;
}

.deadlines__list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: $space-8;
}

.deadlines__item {
  display: flex;
  align-items: center;
  gap: $space-10;
  text-align: left;
  padding: $space-9 $space-12;
  background: var(--input-background);
  border-radius: $radius-md;
  min-width: 0;

  &:hover {
    border-color: var(--color-danger);
  }
}

.deadlines__kind {
  color: var(--color-text-muted);
  width: 1.2em;
  flex-shrink: 0;
}

.deadlines__title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
