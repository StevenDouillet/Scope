<script lang="ts">
  import PageHeader from '../components/layout/PageHeader.svelte';
  import TagBar from '../components/tags/TagBar.svelte';
  import TasksBoard from '../components/tasks/TasksBoard.svelte';
  import { tasksStore } from '../lib/stores/tasks.svelte';

  const description = $derived(
    `Glisse les cartes de gauche à droite pour faire avancer tes tâches · ${tasksStore.openCount} à traiter`,
  );
</script>

<PageHeader title="Tâches" {description} />

<TagBar />
<TasksBoard />
