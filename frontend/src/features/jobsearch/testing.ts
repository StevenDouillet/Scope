import type { JobApplication } from '@/services/api/jobApplicationsApi';

/** Candidature de test ; les champs omis prennent des valeurs neutres. */
export function aJob(overrides: Partial<JobApplication> = {}): JobApplication {
  const status = overrides.status ?? 'APPLIED';
  return {
    id: 'job-1',
    company: 'Acme',
    role: 'Développeur',
    url: '',
    notes: '',
    status,
    appliedAt: status === 'WISHLIST' ? null : '2026-12-10T10:00:00Z',
    lastActivityAt: '2026-12-10T10:00:00Z',
    deadline: null,
    closed: status === 'REJECTED',
    position: 0,
    createdAt: '2026-12-10T10:00:00Z',
    updatedAt: '2026-12-10T10:00:00Z',
    ...overrides,
  };
}
