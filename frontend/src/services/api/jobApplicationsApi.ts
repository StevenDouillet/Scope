import { http } from './httpClient';

/** Étape d'une candidature (colonne du kanban). */
export type JobApplicationStatus = 'WISHLIST' | 'APPLIED' | 'INTERVIEW' | 'OFFER' | 'REJECTED';

/** Candidature renvoyée par l'API. */
export interface JobApplication {
  id: string;
  company: string;
  role: string;
  url: string;
  notes: string;
  status: JobApplicationStatus;
  /** Premier envoi (ISO), `null` tant qu'on n'a pas postulé. */
  appliedAt: string | null;
  /** Dernier mouvement (ISO) : candidature, relance ou changement d'étape. */
  lastActivityAt: string;
  /** Échéance `AAAA-MM-JJ`, ou `null`. */
  deadline: string | null;
  /** Vrai si la candidature est refusée. */
  closed: boolean;
  /** Rang dans la colonne du kanban ; 0 = pas placée, en tête. */
  position: number;
  createdAt: string;
  updatedAt: string;
}

/** Champs saisis à la création. */
export interface NewJobApplication {
  company: string;
  role: string;
  url: string;
  status: JobApplicationStatus;
}

/** État complet d'une candidature envoyé à l'API. */
export type JobApplicationChanges = Pick<
  JobApplication,
  'company' | 'role' | 'url' | 'notes' | 'status' | 'deadline'
>;

/** Appels HTTP de la page Recherche d'emploi. */
export const jobApplicationsApi = {
  /** Candidatures de l'utilisateur, déjà triées pour l'affichage. */
  list: () => http.get<JobApplication[]>('/job-applications'),

  create: (input: NewJobApplication) => http.post<JobApplication>('/job-applications', input),

  update: (id: string, changes: JobApplicationChanges) =>
    http.put<JobApplication>(`/job-applications/${id}`, changes),

  /** « J'ai relancé ». */
  recordFollowUp: (id: string) => http.post<JobApplication>(`/job-applications/${id}/follow-ups`),

  remove: (id: string) => http.delete<undefined>(`/job-applications/${id}`),
};
