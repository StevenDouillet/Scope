<script lang="ts">
  import PageHeader from '../components/layout/PageHeader.svelte';
  import ProjectsBoard from '../components/projects/ProjectsBoard.svelte';
  import TagBar from '../components/tags/TagBar.svelte';
  import { projectsStore } from '../lib/stores/projects.svelte';
</script>

<PageHeader
  title="Projets"
  description="Glisse un projet de colonne en colonne · {projectsStore.activeCount} en cours, {projectsStore.ideaCount} idées"
/>

<TagBar />
<ProjectsBoard />
