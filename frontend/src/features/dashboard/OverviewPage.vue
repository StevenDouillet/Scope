<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import { useNow } from '@/composables/useNow';
import JobEditDialog from '@/features/jobsearch/JobEditDialog.vue';
import { useJobApplications } from '@/features/jobsearch/useJobApplications';
import ProjectEditDialog from '@/features/projects/ProjectEditDialog.vue';
import { useProjects, type ProjectChanges } from '@/features/projects/useProjects';
import { useShortcuts } from '@/features/shortcuts/useShortcuts';
import TaskEditDialog from '@/features/tasks/TaskEditDialog.vue';
import { nextTaskStatus } from '@/features/tasks/taskStatuses';
import { useTasks } from '@/features/tasks/useTasks';
import WeatherCard from '@/features/weather/WeatherCard.vue';
import { useWeather } from '@/features/weather/useWeather';
import { filterByTag } from '@/features/workitems/tags';
import type { JobApplicationChanges } from '@/services/api/jobApplicationsApi';

import type { TaskChanges } from '@/services/api/tasksApi';
import { useSessionStore } from '@/stores/session';
import { useToastStore } from '@/stores/toast';
import { longDate, isoWeek } from '@/utils/date';
import { upcomingDeadlines, type DeadlineSource } from '@/utils/deadlines';
import { greeting } from '@/utils/greeting';
import ActiveProjectsCard from './ActiveProjectsCard.vue';
import DeadlinesCard from './DeadlinesCard.vue';
import JobsSummaryCard from './JobsSummaryCard.vue';
import MetricsRow from './MetricsRow.vue';
import SearchBar from './SearchBar.vue';
import ShortcutStrip from './ShortcutStrip.vue';
import TaskListCard from './TaskListCard.vue';

/**
 * Vue d'ensemble (nouvel onglet) : chaque bloc lit les mêmes données que sa
 * page, sans agrégat côté serveur ni cache ; les actions passent par les mêmes
 * composables, donc les mêmes règles et le même enregistrement.
 */
const session = useSessionStore();
const toast = useToastStore();
const now = useNow();
const { place } = useWeather();
const taskList = useTasks();
const projectList = useProjects();
const jobList = useJobApplications();
const shortcutList = useShortcuts();
const { tasks } = taskList;
const { projects } = projectList;
const { jobs } = jobList;
const { shortcuts } = shortcutList;

const loaded = ref(false);
const loadError = computed(
  () =>
    taskList.loadError.value ||
    projectList.loadError.value ||
    jobList.loadError.value ||
    shortcutList.loadError.value,
);

// « Bonjour Steven » : formule selon l'heure, prénom issu du compte Google.
const title = computed(() => [greeting(now.value), session.firstName].filter(Boolean).join(' '));
const description = computed(() =>
  [longDate(now.value), `Semaine ${String(isoWeek(now.value))}`, place.value?.name]
    .filter(Boolean)
    .join(' · '),
);

const taskCounts = computed(() => ({
  todo: tasks.value.filter((task) => task.status === 'TODO').length,
  doing: tasks.value.filter((task) => task.status === 'DOING').length,
  waiting: tasks.value.filter((task) => task.status === 'WAITING').length,
}));

/** Filtre d'étiquette propre à cette page (réinitialisé en la quittant). */
const activeTag = ref<string | null>(null);
const openTasks = computed(() =>
  filterByTag(tasks.value, activeTag.value).filter((task) => task.status !== 'DONE'),
);
const activeProjects = computed(() =>
  projects.value.filter((project) => project.status === 'ACTIVE'),
);

const deadlines = computed(() =>
  upcomingDeadlines(
    [
      ...tasks.value
        .filter((task) => task.status !== 'DONE')
        .map((task) => ({
          kind: 'task' as const,
          id: task.id,
          title: task.title,
          deadline: task.deadline,
        })),
      ...projects.value
        .filter((project) => project.status !== 'DONE')
        .map((project) => ({
          kind: 'project' as const,
          id: project.id,
          title: project.title,
          deadline: project.deadline,
        })),
      ...jobs.value
        .filter((job) => job.status !== 'REJECTED')
        .map((job) => ({
          kind: 'job' as const,
          id: job.id,
          title: job.role ? `${job.company} · ${job.role}` : job.company,
          deadline: job.deadline,
        })),
    ],
    now.value,
  ),
);

const editing = ref<{ kind: DeadlineSource; id: string } | null>(null);
const editedTask = computed(() =>
  editing.value?.kind === 'task'
    ? tasks.value.find((task) => task.id === editing.value?.id)
    : undefined,
);
const editedProject = computed(() =>
  editing.value?.kind === 'project'
    ? projects.value.find((project) => project.id === editing.value?.id)
    : undefined,
);
const editedJob = computed(() =>
  editing.value?.kind === 'job'
    ? jobs.value.find((job) => job.id === editing.value?.id)
    : undefined,
);

function open(kind: DeadlineSource, id: string): void {
  editing.value = { kind, id };
}

async function saved(update: Promise<boolean>): Promise<void> {
  editing.value = null;
  if (await update) toast.notify('Modifications enregistrées');
}

const saveTask = (id: string, changes: TaskChanges) => saved(taskList.change(id, changes));
const saveProject = (id: string, changes: ProjectChanges) => saved(projectList.change(id, changes));
const saveJob = (id: string, changes: JobApplicationChanges) => saved(jobList.change(id, changes));

function nextStatus(id: string): void {
  const task = tasks.value.find((candidate) => candidate.id === id);
  if (task) void taskList.setStatus(id, nextTaskStatus(task.status));
}

function toggleTag(key: string): void {
  activeTag.value = activeTag.value === key ? null : key;
}

onMounted(async () => {
  await Promise.all([taskList.load(), projectList.load(), jobList.load(), shortcutList.load()]);
  loaded.value = true;
});
</script>

<template>
  <PageHeader :title="title" :description="description" />

  <div v-if="loadError" class="box empty" role="alert">
    Impossible de charger la vue d'ensemble. Vérifie ta connexion puis recharge la page.
  </div>
  <template v-else-if="loaded">
    <ShortcutStrip :shortcuts="shortcuts" />
    <SearchBar />
    <MetricsRow
      :now="now"
      :task-counts="taskCounts"
      :active-projects="activeProjects.length"
      :project-ideas="projectList.ideaCount.value"
    />
    <DeadlinesCard :entries="deadlines" @open="open" />

    <div class="full"><WeatherCard /></div>
    <div class="split">
      <TaskListCard
        :tasks="openTasks"
        :counts="taskCounts"
        :active-tag="activeTag"
        @add="taskList.add"
        @toggle-done="taskList.toggleDone"
        @toggle-priority="taskList.togglePriority"
        @next-status="nextStatus"
        @rename="taskList.rename"
        @edit="open('task', $event)"
        @remove="taskList.remove"
        @toggle-tag="toggleTag"
      />
      <div class="overview__stack">
        <ActiveProjectsCard :projects="activeProjects" :idea-count="projectList.ideaCount.value" />
        <JobsSummaryCard :jobs="jobs" :now="now" />
      </div>
    </div>
  </template>

  <TaskEditDialog
    v-if="editedTask"
    :key="editedTask.id"
    :task="editedTask"
    @save="saveTask(editedTask.id, $event)"
    @close="editing = null"
  />
  <ProjectEditDialog
    v-if="editedProject"
    :key="editedProject.id"
    :project="editedProject"
    @save="saveProject(editedProject.id, $event)"
    @close="editing = null"
  />
  <JobEditDialog
    v-if="editedJob"
    :key="editedJob.id"
    :job="editedJob"
    @save="saveJob(editedJob.id, $event)"
    @close="editing = null"
  />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.overview__stack {
  display: flex;
  flex-direction: column;
  gap: $space-16;
  min-width: 0;
}
</style>
