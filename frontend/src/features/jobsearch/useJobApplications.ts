import { computed, ref } from 'vue';
import { useServerSync } from '@/features/workitems/useServerSync';
import {
  jobApplicationsApi,
  type JobApplication,
  type JobApplicationChanges,
  type JobApplicationStatus,
  type NewJobApplication,
} from '@/services/api/jobApplicationsApi';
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

  /** Applique localement puis enregistre l'état complet d'une candidature. */
  async function change(id: string, update: Partial<JobApplicationChanges>): Promise<boolean> {
    const job = find(id);
    if (!job) return false;
    const changes = { ...changesOf(job), ...update };
    if (changes.status !== job.status) {
      const now = new Date().toISOString();
      job.lastActivityAt = now;
      if (!job.appliedAt && changes.status !== 'WISHLIST') job.appliedAt = now;
    }
    Object.assign(job, changes, { closed: changes.status === 'REJECTED' });
    jobs.value = sortJobs(jobs.value);
    return persist(() => jobApplicationsApi.update(id, changes));
  }

  /** Ajoute une candidature et confirme par un message, comme l'existant. */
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

  return { jobs, loaded, loadError, stats, load, add, change, setStatus, recordFollowUp, remove };
}
