<script setup lang="ts">
import { computed } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import DeadlineBadge from '@/components/ui/DeadlineBadge.vue';
import type { UpcomingDeadline, WorkItemType } from '@/services/api/workItemsApi';

/** Échéances telles que renvoyées par le serveur (déjà filtrées et triées). */
const props = defineProps<{ entries: readonly UpcomingDeadline[] }>();

const emit = defineEmits<{
  /** Clic sur une échéance : ouvrir la fenêtre d'édition de l'élément. */
  open: [type: WorkItemType, id: string];
}>();

const KIND: Record<WorkItemType, { glyph: string; label: string }> = {
  TASK: { glyph: '✓', label: 'Tâche' },
  PROJECT: { glyph: '◆', label: 'Projet' },
  JOB_APPLICATION: { glyph: '◎', label: 'Emploi' },
};

const subtitle = computed(() => {
  const count = props.entries.length;
  if (!count) return "Rien d'urgent dans les 30 prochains jours";
  const overdue = props.entries.filter((entry) => entry.days < 0).length;
  return `${String(count)} échéance${count > 1 ? 's' : ''} à moins d'un mois${overdue ? ` · ${String(overdue)} en retard` : ''}`;
});
</script>

<template>
  <div class="deadlines">
    <AppCard title="Deadlines du mois" :subtitle="subtitle">
      <div v-if="entries.length" class="deadlines__list">
        <button
          v-for="entry in entries"
          :key="entry.type + entry.id"
          type="button"
          class="deadlines__item"
          @click="emit('open', entry.type, entry.id)"
        >
          <span class="deadlines__kind" :title="KIND[entry.type].label">{{
            KIND[entry.type].glyph
          }}</span>
          <span class="deadlines__title">{{ entry.title }}</span>
          <DeadlineBadge :deadline="entry.deadline" />
        </button>
      </div>
      <p v-else class="empty">Ajoute une deadline depuis le bouton ✎ d'une carte.</p>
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
