import { computed, ref } from 'vue';
import { placeInColumn } from '@/features/workitems/boardOrder';
import { useServerSync } from '@/features/workitems/useServerSync';
import {
  jobApplicationsApi,
  type JobApplication,
  type JobApplicationChanges,
  type JobApplicationStatus,
  type NewJobApplication,
} from '@/services/api/jobApplicationsApi';
import { workItemsApi } from '@/services/api/workItemsApi';
import { useCountersStore } from '@/stores/counters';
import { useToastStore } from '@/stores/toast';
import { changesOf, jobStats, sortJobs } from './jobStatuses';

/**
 * Candidatures de la page et actions associées.
 *
 * Même fonctionnement que les pages Tâches et Projets : l'écran est mis à jour
 * tout de suite, l'état complet est envoyé à l'API, puis la liste est
 * rechargée. Un changement d'étape et une relance comptent comme un mouvement
 * (délai avant relance remis à zéro).
 */
export function useJobApplications() {
  const toast = useToastStore();
  const counters = useCountersStore();
  const jobs = ref<JobApplication[]>([]);
  const loaded = ref(false);
  const loadError = ref(false);

  const stats = computed(() => jobStats(jobs.value));

  async function reload(): Promise<void> {
    jobs.value = await jobApplicationsApi.list();
    counters.jobFollowUps = jobStats(jobs.value).followUps;
  }

  const { persist } = useServerSync(reload);

  /** Premier chargement de la page. */
  async function load(): Promise<void> {
    try {
      await reload();
      loadError.value = false;
    } catch {
      loadError.value = true;
    } finally {
      loaded.value = true;
    }
  }

  function find(id: string): JobApplication | undefined {
    return jobs.value.find((job) => job.id === id);
  }

  /** Applique un état à l'écran, avec les dates que le serveur posera sur un changement d'étape. */
  function applyLocally(job: JobApplication, changes: JobApplicationChanges): void {
    if (changes.status !== job.status) {
      const now = new Date().toISOString();
      job.lastActivityAt = now;
      job.position = 0;
      if (!job.appliedAt && changes.status !== 'WISHLIST') job.appliedAt = now;
    }
    Object.assign(job, changes, { closed: changes.status === 'REJECTED' });
  }

  /** Applique localement puis enregistre l'état complet d'une candidature. */
  async function change(id: string, update: Partial<JobApplicationChanges>): Promise<boolean> {
    const job = find(id);
    if (!job) return false;
    const changes = { ...changesOf(job), ...update };
    applyLocally(job, changes);
    jobs.value = sortJobs(jobs.value);
    return persist(() => jobApplicationsApi.update(id, changes));
  }

  /** Ajoute une candidature et confirme par un message. */
  async function add(input: NewJobApplication): Promise<void> {
    const company = input.company.trim();
    if (!company) return;
    const saved = await persist(() =>
      jobApplicationsApi.create({
        company,
        role: input.role.trim(),
        url: input.url.trim(),
        status: input.status,
      }),
    );
    if (saved) toast.notify(`Candidature « ${company} » ajoutée`);
  }

  const setStatus = (id: string, status: JobApplicationStatus) => change(id, { status });

  /** Glisser-déposer : place la candidature dans une étape, avant `beforeId` ou à la fin. */
  async function move(
    id: string,
    status: JobApplicationStatus,
    beforeId: string | null,
  ): Promise<boolean> {
    const job = find(id);
    if (!job) return false;
    const statusChanged = job.status !== status;
    const changes = { ...changesOf(job), status };
    applyLocally(job, changes);
    const ids = placeInColumn(jobs.value, job, beforeId);
    jobs.value = sortJobs(jobs.value);
    return persist(async () => {
      if (statusChanged) await jobApplicationsApi.update(id, changes);
      await workItemsApi.reorder('JOB_APPLICATION', ids);
    });
  }

  /** « J'ai relancé » : le délai avant la prochaine relance repart de zéro. */
  async function recordFollowUp(id: string): Promise<boolean> {
    const job = find(id);
    if (!job) return false;
    job.lastActivityAt = new Date().toISOString();
    return persist(() => jobApplicationsApi.recordFollowUp(id));
  }

  async function remove(id: string): Promise<void> {
    jobs.value = jobs.value.filter((job) => job.id !== id);
    await persist(() => jobApplicationsApi.remove(id));
  }

  return {
    jobs,
    loaded,
    loadError,
    stats,
    load,
    add,
    change,
    move,
    setStatus,
    recordFollowUp,
    remove,
  };
}
