import type { KanbanColumn } from '@/components/ui/kanban';
import { labelled } from '@/i18n';
import type {
  JobApplication,
  JobApplicationChanges,
  JobApplicationStatus,
} from '@/services/api/jobApplicationsApi';

/** Étapes et libellés, dans l'ordre des colonnes. */
export const JOB_STATUSES: readonly { value: JobApplicationStatus; readonly label: string }[] = [
  labelled('WISHLIST', 'jobs.status.wishlist'),
  labelled('APPLIED', 'jobs.status.applied'),
  labelled('INTERVIEW', 'jobs.status.interview'),
  labelled('OFFER', 'jobs.status.offer'),
  labelled('REJECTED', 'jobs.status.rejected'),
];

const COLUMN_COLORS: Record<JobApplicationStatus, string> = {
  WISHLIST: 'var(--color-text-muted)',
  APPLIED: 'var(--color-info)',
  INTERVIEW: 'var(--color-primary)',
  OFFER: 'var(--color-success)',
  REJECTED: 'var(--color-rejected)',
};

export const JOB_COLUMNS: readonly KanbanColumn<JobApplicationStatus>[] = JOB_STATUSES.map(
  (status) => ({
    value: status.value,
    get label() {
      return status.label;
    },
    color: COLUMN_COLORS[status.value],
  }),
);

/** Longueurs maximales saisies. */
export const COMPANY_MAX_LENGTH = 60;
export const ROLE_MAX_LENGTH = 80;
export const NOTES_MAX_LENGTH = 500;

/** Sans nouvelles depuis ce nombre de jours → relance conseillée. */
export const FOLLOW_UP_DAYS = 7;
const DAY_MS = 86_400_000;

/** Jours entiers écoulés depuis un instant ISO. */
export function daysSince(iso: string, now: Date = new Date()): number {
  return Math.max(0, Math.floor((now.getTime() - Date.parse(iso)) / DAY_MS));
}

/** Postulé ou en entretien, sans mouvement depuis {@link FOLLOW_UP_DAYS} jours. */
export function needsFollowUp(job: JobApplication, now: Date = new Date()): boolean {
  return (
    (job.status === 'APPLIED' || job.status === 'INTERVIEW') &&
    daysSince(job.lastActivityAt, now) >= FOLLOW_UP_DAYS
  );
}

const ORDER: Record<JobApplicationStatus, number> = {
  OFFER: 0,
  INTERVIEW: 1,
  APPLIED: 2,
  WISHLIST: 3,
  REJECTED: 4,
};

/**
 * Offres, entretiens, postulées, à postuler, refusées ; puis ordre choisi sur le kanban ;
 * les cartes pas encore placées : relances d'abord, puis dernier mouvement le plus récent.
 * Même ordre que le backend.
 */
export function sortJobs(
  jobs: readonly JobApplication[],
  now: Date = new Date(),
): JobApplication[] {
  return [...jobs].sort(
    (a, b) =>
      ORDER[a.status] - ORDER[b.status] ||
      a.position - b.position ||
      Number(needsFollowUp(b, now)) - Number(needsFollowUp(a, now)) ||
      b.lastActivityAt.localeCompare(a.lastActivityAt),
  );
}

/** Indicateurs du haut de page et de la vue d'ensemble. */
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

export function jobStats(jobs: readonly JobApplication[], now: Date = new Date()): JobStats {
  const sent = jobs.filter((job) => job.status !== 'WISHLIST');
  const answered = sent.filter((job) => job.status !== 'APPLIED').length;
  return {
    total: jobs.length,
    sent: sent.length,
    active: jobs.filter((job) => job.status === 'APPLIED' || job.status === 'INTERVIEW').length,
    interviews: jobs.filter((job) => job.status === 'INTERVIEW').length,
    offers: jobs.filter((job) => job.status === 'OFFER').length,
    followUps: jobs.filter((job) => needsFollowUp(job, now)).length,
    responseRate: sent.length ? (answered / sent.length) * 100 : 0,
  };
}

/** État modifiable d'une candidature, base d'un envoi complet à l'API. */
export function changesOf(job: JobApplication): JobApplicationChanges {
  return {
    company: job.company,
    role: job.role,
    url: job.url,
    notes: job.notes,
    status: job.status,
    deadline: job.deadline,
  };
}
