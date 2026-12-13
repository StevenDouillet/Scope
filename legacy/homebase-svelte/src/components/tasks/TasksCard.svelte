<script lang="ts">
  import type { TaskFilter } from '../../lib/models';
  import { tasksStore } from '../../lib/stores/tasks.svelte';
  import Card from '../ui/Card.svelte';
  import TaskForm from './TaskForm.svelte';
  import TaskItem from './TaskItem.svelte';

  const subtitle = $derived(
    tasksStore.openCount
      ? `${tasksStore.count.todo} à faire · ${tasksStore.count.doing} en cours · ${tasksStore.count.waiting} en attente`
      : 'Tout est à jour',
  );

  const EMPTY: Record<TaskFilter, string> = {
    active: 'Rien à faire pour le moment.',
    todo: 'Rien à faire.',
    doing: 'Aucune tâche en cours.',
    waiting: 'Rien en attente.',
    done: 'Aucune tâche terminée.',
    all: 'Aucune tâche.',
  };
</script>

<Card title="Quotidien" {subtitle}>
  <TaskForm />

  <ul>
    {#each tasksStore.visible as task (task.id)}
      <TaskItem {task} />
    {:else}
      <li class="empty">{EMPTY[tasksStore.filter]}</li>
    {/each}
  </ul>
</Card>

<style>
  ul {
    list-style: none;
    margin: 0;
    padding: 0;
    max-height: 380px;
    overflow-y: auto;
  }
</style>
