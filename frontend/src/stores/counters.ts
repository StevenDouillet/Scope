import { defineStore } from 'pinia';
import { ref } from 'vue';
import { jobStats } from '@/features/jobsearch/jobStatuses';
import { garageApi } from '@/services/api/garageApi';
import { jobApplicationsApi } from '@/services/api/jobApplicationsApi';
import { tasksApi } from '@/services/api/tasksApi';
import { localIsoDate } from '@/utils/date';
import { useModulesStore } from './modules';

/**
 * Compteurs du menu (tâches à traiter, candidatures à relancer, alertes du garage), visibles
 * sur toutes les pages. Seuls les nombres sont gardés, pas les listes : ils sont lus au
 * démarrage puis mis à jour par les pages concernées à chaque rechargement de leurs données.
 * Un module désactivé n'est pas interrogé.
 */
export const useCountersStore = defineStore('counters', () => {
  const modules = useModulesStore();
  const openTasks = ref(0);
  const jobFollowUps = ref(0);
  /** Échéances du garage dépassées (rouges) et à prévoir (jaunes). */
  const garageOverdue = ref(0);
  const garageDueSoon = ref(0);

  async function refreshTasks(): Promise<void> {
    const tasks = await tasksApi.list();
    openTasks.value = tasks.filter((task) => task.status !== 'DONE').length;
  }

  async function refreshJobs(): Promise<void> {
    jobFollowUps.value = jobStats(await jobApplicationsApi.list()).followUps;
  }

  async function refreshGarage(): Promise<void> {
    const alerts = await garageApi.alerts(localIsoDate(new Date()));
    garageOverdue.value = alerts.filter((alert) => alert.level === 'OVERDUE').length;
    garageDueSoon.value = alerts.length - garageOverdue.value;
  }

  /** Lecture initiale ; un échec laisse le compteur tel quel, sans gêner les autres. */
  async function refresh(): Promise<void> {
    await modules.ensureLoaded();
    await Promise.allSettled([
      modules.isEnabled('TASKS') && refreshTasks(),
      modules.isEnabled('JOB_SEARCH') && refreshJobs(),
      modules.isEnabled('GARAGE') && refreshGarage(),
    ]);
  }

  return { openTasks, jobFollowUps, garageOverdue, garageDueSoon, refresh };
});
