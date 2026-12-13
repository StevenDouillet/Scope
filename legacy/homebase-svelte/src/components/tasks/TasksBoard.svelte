<script lang="ts">
  import { sortTasks, TASK_STATUSES } from '../../lib/domain/tasks';
  import type { Task, TaskStatus } from '../../lib/models';
  import { tagsStore } from '../../lib/stores/tags.svelte';
  import { tasksStore } from '../../lib/stores/tasks.svelte';
  import Kanban from '../ui/Kanban.svelte';
  import TaskCard from './TaskCard.svelte';
  import TaskForm from './TaskForm.svelte';

  const COLORS: Record<TaskStatus, string> = {
    todo: 'var(--muted)',
    doing: 'var(--accent)',
    waiting: 'var(--blue)',
    done: '#6fd3a0',
  };
  const columns = TASK_STATUSES.map((s) => ({
    ...s,
    label: s.value === 'done' ? 'Terminées' : s.label,
    color: COLORS[s.value],
  }));

  const items = $derived(sortTasks(tagsStore.filter(tasksStore.items)));
</script>

<div class="form"><TaskForm /></div>
<Kanban
  {columns}
  {items}
  statusOf={(t: Task) => t.status}
  onmove={(id, status) => tasksStore.setStatus(id, status)}
>
  {#snippet card(task)}<TaskCard {task} />{/snippet}
</Kanban>

<style>
  .form {
    margin-bottom: 10px;
  }
</style>
