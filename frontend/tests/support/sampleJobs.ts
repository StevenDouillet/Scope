/**
 * Jeu de candidatures commun aux tests e2e et à la comparaison visuelle.
 * Les dates sont relatives au moment du test (en jours).
 */
export interface SampleJob {
  company: string;
  role: string;
  url: string;
  notes: string;
  status: 'WISHLIST' | 'APPLIED' | 'INTERVIEW' | 'OFFER' | 'REJECTED';
  appliedDaysAgo: number | null;
  lastActivityDaysAgo: number;
  deadlineInDays: number | null;
}

export const SAMPLE_JOBS: readonly SampleJob[] = [
  {
    company: 'Doctolib',
    role: 'Développeur Java',
    url: 'https://www.welcometothejungle.com/fr/jobs/1',
    notes: '',
    status: 'INTERVIEW',
    appliedDaysAgo: 12,
    lastActivityDaysAgo: 2,
    deadlineInDays: 3,
  },
  {
    company: 'Qonto',
    role: 'Backend Engineer',
    url: '',
    notes: 'Contact : Léa (RH)',
    status: 'APPLIED',
    appliedDaysAgo: 10,
    lastActivityDaysAgo: 10,
    deadlineInDays: null,
  },
  {
    company: 'Alan',
    role: '',
    url: '',
    notes: '',
    status: 'APPLIED',
    appliedDaysAgo: 1,
    lastActivityDaysAgo: 1,
    deadlineInDays: null,
  },
  {
    company: 'Back Market',
    role: 'Tech Lead',
    url: '',
    notes: '',
    status: 'WISHLIST',
    appliedDaysAgo: null,
    lastActivityDaysAgo: 4,
    deadlineInDays: null,
  },
  {
    company: 'Swile',
    role: 'Développeur',
    url: '',
    notes: '',
    status: 'REJECTED',
    appliedDaysAgo: 30,
    lastActivityDaysAgo: 15,
    deadlineInDays: null,
  },
];

const DAY_MS = 86_400_000;

/** Instant situé `days` jours avant `now` (une heure de marge pour éviter les bascules de jour). */
export const daysAgoMs = (days: number, now = Date.now()): number =>
  now - days * DAY_MS - 3_600_000;
