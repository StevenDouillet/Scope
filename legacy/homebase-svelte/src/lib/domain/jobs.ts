import type { JobApplication, JobFilter, JobStatus } from '../models';
import { uid } from '../utils/id';
import { normalizeUrl } from '../utils/url';

export const JOB_STATUSES: readonly { value: JobStatus; label: string }[] = [
  { value: 'wishlist', label: 'À postuler' },
  { value: 'applied', label: 'Postulé' },
  { value: 'interview', label: 'Entretien' },
  { value: 'offer', label: 'Offre' },
  { value: 'rejected', label: 'Refusé' },
];

export const jobStatusLabel = (status: JobStatus): string =>
  JOB_STATUSES.find((s) => s.value === status)?.label ?? status;

/** Sans nouvelles depuis ce nombre de jours → relance conseillée. */
export const FOLLOW_UP_DAYS = 7;
const DAY = 86_400_000;

export const daysSince = (ts: number, now = Date.now()): number =>
  Math.max(0, Math.floor((now - ts) / DAY));

/** Postulé ou en entretien, sans mouvement depuis FOLLOW_UP_DAYS jours. */
export const needsFollowUp = (job: JobApplication, now = Date.now()): boolean =>
  (job.status === 'applied' || job.status === 'interview') &&
  daysSince(job.updated, now) >= FOLLOW_UP_DAYS;

export function createJob(
  input: { company: string; role: string; url?: string; status?: JobStatus },
  now = Date.now(),
): JobApplication {
  const status = input.status ?? 'applied';
  const url = input.url?.trim() ? normalizeUrl(input.url) : '';
  return {
    id: uid(),
    company: input.company.trim(),
    role: input.role.trim(),
    url,
    status,
    appliedAt: status === 'wishlist' ? null : now,
    updated: now,
    notes: '',
    created: now,
  };
}

/** Changement d'étape : date la candidature si besoin et compte comme un mouvement. */
export function withStatus(
  job: JobApplication,
  status: JobStatus,
  now = Date.now(),
): JobApplication {
  return {
    ...job,
    status,
    appliedAt: job.appliedAt ?? (status === 'wishlist' ? null : now),
    updated: now,
  };
}

export const filterJobs = (
  jobs: readonly JobApplication[],
  filter: JobFilter,
  now = Date.now(),
): JobApplication[] =>
  jobs.filter((j) =>
    filter === 'all' ? true : filter === 'followup' ? needsFollowUp(j, now) : j.status === filter,
  );

const ORDER: Record<JobStatus, number> = {
  offer: 0,
  interview: 1,
  applied: 2,
  wishlist: 3,
  rejected: 4,
};

/** Offres, entretiens, postulées (relances d'abord), à postuler, refusées. */
export const sortJobs = (jobs: readonly JobApplication[], now = Date.now()): JobApplication[] =>
  [...jobs].sort(
    (a, b) =>
      ORDER[a.status] - ORDER[b.status] ||
      Number(needsFollowUp(b, now)) - Number(needsFollowUp(a, now)) ||
      b.updated - a.updated,
  );

export interface JobStats {
  total: number;
  sent: number;
  active: number;
  interviews: number;
  offers: number;
  followUps: number;
  /** Part des candidatures envoyées ayant obtenu une réponse (entretien, offre ou refus). */
  responseRate: number;
}

export function jobStats(jobs: readonly JobApplication[], now = Date.now()): JobStats {
  const sent = jobs.filter((j) => j.status !== 'wishlist');
  const answered = sent.filter((j) => j.status !== 'applied').length;
  return {
    total: jobs.length,
    sent: sent.length,
    active: jobs.filter((j) => j.status === 'applied' || j.status === 'interview').length,
    interviews: jobs.filter((j) => j.status === 'interview').length,
    offers: jobs.filter((j) => j.status === 'offer').length,
    followUps: jobs.filter((j) => needsFollowUp(j, now)).length,
    responseRate: sent.length ? (answered / sent.length) * 100 : 0,
  };
}
