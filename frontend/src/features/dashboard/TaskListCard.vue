<script setup lang="ts">
import { computed } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import TaskForm from '@/features/tasks/TaskForm.vue';
import type { Task } from '@/services/api/tasksApi';
import TaskListItem from './TaskListItem.vue';

const props = defineProps<{
  /** Tâches ouvertes à afficher, déjà filtrées et triées. */
  tasks: readonly Task[];
  counts: { todo: number; doing: number; waiting: number };
  activeTag: string | null;
}>();

const emit = defineEmits<{
  add: [title: string, priority: boolean];
  toggleDone: [id: string];
  togglePriority: [id: string];
  nextStatus: [id: string];
  rename: [id: string, title: string];
  edit: [id: string];
  remove: [id: string];
  toggleTag: [key: string];
}>();

const subtitle = computed(() => {
  const { todo, doing, waiting } = props.counts;
  return todo + doing + waiting
    ? `${String(todo)} à faire · ${String(doing)} en cours · ${String(waiting)} en attente`
    : 'Tout est à jour';
});
</script>

<template>
  <AppCard title="Quotidien" :subtitle="subtitle">
    <TaskForm @add="(title, priority) => emit('add', title, priority)" />
    <ul class="task-list">
      <TaskListItem
        v-for="task in tasks"
        :key="task.id"
        :task="task"
        :active-tag="activeTag"
        @toggle-done="emit('toggleDone', task.id)"
        @toggle-priority="emit('togglePriority', task.id)"
        @next-status="emit('nextStatus', task.id)"
        @rename="emit('rename', task.id, $event)"
        @edit="emit('edit', task.id)"
        @remove="emit('remove', task.id)"
        @toggle-tag="emit('toggleTag', $event)"
      />
      <li v-if="!tasks.length" class="empty">Rien à faire pour le moment.</li>
    </ul>
  </AppCard>
</template>

<style scoped lang="scss">
.task-list {
  list-style: none;
  margin: 0;
  padding: 0;
  max-height: 380px;
  overflow-y: auto;
}
</style>
