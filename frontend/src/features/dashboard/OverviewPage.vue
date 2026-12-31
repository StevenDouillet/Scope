<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import PageSkeleton from '@/components/ui/PageSkeleton.vue';
import { useFreshData } from '@/composables/useFreshData';
import { useNow } from '@/composables/useNow';
import UpcomingEventsCard from '@/features/calendar/UpcomingEventsCard.vue';
import JobEditDialog from '@/features/jobsearch/JobEditDialog.vue';
import { useJobApplications } from '@/features/jobsearch/useJobApplications';
import DeliveredStrip from '@/features/projects/DeliveredStrip.vue';
import EnergySummaryCard from '@/features/energy/EnergySummaryCard.vue';
import GarageSummaryCard from '@/features/garage/GarageSummaryCard.vue';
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
import {
  workItemsApi,
  type UpcomingDeadline,
  type WorkItemStats,
  type WorkItemType,
} from '@/services/api/workItemsApi';
import { t } from '@/i18n';
import { useModulesStore } from '@/stores/modules';
import { useSessionStore } from '@/stores/session';
import { useToastStore } from '@/stores/toast';
import { isoWeek, localIsoDate, longDate } from '@/utils/date';
import { greeting } from '@/utils/greeting';
import ActiveProjectsCard from './ActiveProjectsCard.vue';
import DeadlinesCard from './DeadlinesCard.vue';
import JobsSummaryCard from './JobsSummaryCard.vue';
import MetricsRow from './MetricsRow.vue';
import SearchBar from './SearchBar.vue';
import ShortcutStrip from './ShortcutStrip.vue';
import TaskListCard from './TaskListCard.vue';

/**
 * Vue d'ensemble (nouvel onglet) : le tableau de bord est composé ici en
 * appelant les endpoints de chaque module (pas d'agrégat serveur, pas de
 * cache) ; les actions passent par les mêmes composables que les pages.
 * Un module désactivé dans les réglages n'y est ni chargé ni affiché.
 * Les « Deadlines du mois » viennent du serveur, qui filtre et trie.
 */
const session = useSessionStore();
const toast = useToastStore();
const now = useNow();
const modules = useModulesStore();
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
// Sans nom choisi dans les réglages, la formule s'affiche seule (« Bonjour »).
const title = computed(() => [greeting(now.value), session.displayName].filter(Boolean).join(' '));
const description = computed(() =>
  [
    longDate(now.value),
    t('dashboard.weekNumber', { week: isoWeek(now.value) }),
    modules.isEnabled('WEATHER') && place.value?.name,
  ]
    .filter(Boolean)
    .join(' · '),
);

/** Filtre d'étiquette propre à cette page (réinitialisé en la quittant). */
const activeTag = ref<string | null>(null);
const openTasks = computed(() =>
  filterByTag(tasks.value, activeTag.value).filter((task) => task.status !== 'DONE'),
);
const activeProjects = computed(() =>
  projects.value.filter((project) => project.status === 'ACTIVE'),
);

const deadlines = ref<UpcomingDeadline[]>([]);
const stats = ref<WorkItemStats[]>([]);

/** Vues calculées par le serveur : échéances du mois et indicateurs. */
async function loadServerViews(): Promise<void> {
  try {
    [deadlines.value, stats.value] = await Promise.all([
      workItemsApi.deadlines(localIsoDate(new Date())),
      workItemsApi.stats(),
    ]);
  } catch {
    // Les cartes gardent les dernières valeurs connues.
  }
}

// Chaque rechargement d'une liste (après un ajout, une modification…) peut
// changer échéances et indicateurs : on les redemande au serveur.
watch([tasks, projects, jobs], () => void loadServerViews());

const countOf = (type: WorkItemType, status: string): number =>
  stats.value.find((entry) => entry.type === type)?.byStatus[status] ?? 0;
const projectIdeas = computed(() => countOf('PROJECT', 'IDEA'));
const taskCounts = computed(() => ({
  todo: countOf('TASK', 'TODO'),
  doing: countOf('TASK', 'DOING'),
  waiting: countOf('TASK', 'WAITING'),
}));

/** Les échéances ne concernent que ces modules ; la colonne de droite, que ceux-là. */
const hasDeadlines = computed(
  () =>
    modules.isEnabled('TASKS') || modules.isEnabled('PROJECTS') || modules.isEnabled('JOB_SEARCH'),
);
const hasSide = computed(
  () =>
    modules.isEnabled('CALENDAR') ||
    modules.isEnabled('PROJECTS') ||
    modules.isEnabled('JOB_SEARCH') ||
    modules.isEnabled('GARAGE') ||
    modules.isEnabled('ENERGY'),
);

const editing = ref<{ type: WorkItemType; id: string } | null>(null);
const editedTask = computed(() =>
  editing.value?.type === 'TASK'
    ? tasks.value.find((task) => task.id === editing.value?.id)
    : undefined,
);
const editedProject = computed(() =>
  editing.value?.type === 'PROJECT'
    ? projects.value.find((project) => project.id === editing.value?.id)
    : undefined,
);
const editedJob = computed(() =>
  editing.value?.type === 'JOB_APPLICATION'
    ? jobs.value.find((job) => job.id === editing.value?.id)
    : undefined,
);

function open(type: WorkItemType, id: string): void {
  editing.value = { type, id };
}

async function saved(update: Promise<boolean>): Promise<void> {
  editing.value = null;
  if (await update) toast.notify(t('common.saved'));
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

useFreshData(async () => {
  await Promise.all([
    modules.isEnabled('TASKS') && taskList.load(),
    modules.isEnabled('PROJECTS') && projectList.load(),
    modules.isEnabled('JOB_SEARCH') && jobList.load(),
    modules.isEnabled('SHORTCUTS') && shortcutList.load(),
  ]);
  loaded.value = true;
});
</script>

<template>
  <PageHeader :title="title" :description="description" />

  <div v-if="loadError" class="box empty" role="alert">
    {{ t('dashboard.loadError') }}
  </div>
  <template v-else-if="loaded">
    <ShortcutStrip v-if="modules.isEnabled('SHORTCUTS')" :shortcuts="shortcuts" />
    <DeliveredStrip :projects="projects" />
    <SearchBar />
    <MetricsRow :now="now" :stats="stats" />
    <DeadlinesCard v-if="hasDeadlines" :entries="deadlines" @open="open" />

    <div v-if="modules.isEnabled('WEATHER')" class="full"><WeatherCard /></div>
    <div class="split" :class="{ 'overview--single': !modules.isEnabled('TASKS') || !hasSide }">
      <TaskListCard
        v-if="modules.isEnabled('TASKS')"
        :tasks="openTasks"
        :counts="taskCounts"
        :active-tag="activeTag"
        @add="taskList.add"
        @toggle-done="taskList.toggleDone"
        @toggle-priority="taskList.togglePriority"
        @next-status="nextStatus"
        @rename="taskList.rename"
        @edit="open('TASK', $event)"
        @remove="taskList.remove"
        @toggle-tag="toggleTag"
      />
      <div v-if="hasSide" class="overview__stack">
        <UpcomingEventsCard v-if="modules.isEnabled('CALENDAR')" :now="now" />
        <ActiveProjectsCard
          v-if="modules.isEnabled('PROJECTS')"
          :projects="activeProjects"
          :idea-count="projectIdeas"
        />
        <JobsSummaryCard v-if="modules.isEnabled('JOB_SEARCH')" :jobs="jobs" :now="now" />
        <GarageSummaryCard v-if="modules.isEnabled('GARAGE')" />
        <EnergySummaryCard v-if="modules.isEnabled('ENERGY')" />
      </div>
    </div>
  </template>
  <PageSkeleton v-else variant="overview" />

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

// Une seule des deux colonnes : elle prend toute la largeur.
.overview--single {
  grid-template-columns: 1fr;
}
</style>
