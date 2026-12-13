import { defineStore } from 'pinia';
import { ref } from 'vue';
import { jobStats } from '@/features/jobsearch/jobStatuses';
import { jobApplicationsApi } from '@/services/api/jobApplicationsApi';
import { tasksApi } from '@/services/api/tasksApi';

/**
 * Compteurs du menu (tâches à traiter, candidatures à relancer), visibles sur
 * toutes les pages. Seuls les deux nombres sont gardés, pas les listes : ils
 * sont lus au démarrage puis mis à jour par les pages Tâches, Emploi et la vue
 * d'ensemble à chaque rechargement de leurs données.
 */
export const useCountersStore = defineStore('counters', () => {
  const openTasks = ref(0);
  const jobFollowUps = ref(0);

  /** Lecture initiale ; un échec laisse les compteurs masqués. */
  async function refresh(): Promise<void> {
    try {
      const [tasks, jobs] = await Promise.all([tasksApi.list(), jobApplicationsApi.list()]);
      openTasks.value = tasks.filter((task) => task.status !== 'DONE').length;
      jobFollowUps.value = jobStats(jobs).followUps;
    } catch {
      // Compteurs facultatifs : la page reste utilisable.
    }
  }

  return { openTasks, jobFollowUps, refresh };
});
