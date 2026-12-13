import { createJob, jobStats, sortJobs, withStatus } from '../domain/jobs';
import type { JobApplication, JobStatus } from '../models';
import { SYNC_KEYS } from '../services/storage-keys';
import { syncStorage } from '../services/sync-storage.service';
import { debounce } from '../utils/debounce';

/** Suivi des candidatures (recherche d'emploi). */
class JobsStore {
  items = $state<JobApplication[]>([]);
  formOpen = $state(false);

  readonly stats = $derived(jobStats(this.items));
  readonly sorted = $derived(sortJobs(this.items));

  readonly save = debounce(() => {
    syncStorage
      .setList(SYNC_KEYS.jobs, $state.snapshot(this.items))
      .catch((e) => console.warn('[jobs] sync', e));
  }, 400);

  async load(): Promise<void> {
    this.items = (await syncStorage.getList<JobApplication>(SYNC_KEYS.jobs)) ?? [];
  }

  async refresh(): Promise<void> {
    if (this.save.pending) return;
    const stored = await syncStorage.getList<JobApplication>(SYNC_KEYS.jobs);
    if (stored) this.items = stored;
  }

  #update(id: string, change: (job: JobApplication) => JobApplication): void {
    const i = this.items.findIndex((j) => j.id === id);
    const job = this.items[i];
    if (!job) return;
    this.items[i] = change(job);
    this.save();
  }

  add(input: { company: string; role: string; url?: string; status?: JobStatus }): void {
    if (!input.company.trim()) return;
    this.items.push(createJob(input));
    this.save();
  }

  setStatus(id: string, status: JobStatus): void {
    this.#update(id, (j) => withStatus(j, status));
  }

  /** « J'ai relancé » : remet le compteur de relance à zéro. */
  followedUp(id: string): void {
    this.#update(id, (j) => ({ ...j, updated: Date.now() }));
  }

  edit(
    id: string,
    fields: Partial<Pick<JobApplication, 'company' | 'role' | 'url' | 'notes' | 'deadline'>>,
  ): void {
    this.#update(id, (j) => ({ ...j, ...fields }));
  }

  remove(id: string): void {
    this.items = this.items.filter((j) => j.id !== id);
    this.save();
  }
}

export const jobsStore = new JobsStore();
