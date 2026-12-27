/**
 * Jeu de projets commun aux tests e2e et à la comparaison visuelle.
 * Les échéances sont relatives au jour du test.
 */
export interface SampleProject {
  title: string;
  status: 'IDEA' | 'ACTIVE' | 'PAUSED' | 'DONE';
  deadlineInDays: number | null;
  subtasks: { title: string; status: 'TODO' | 'ACTIVE' | 'DONE' }[];
}

export const SAMPLE_PROJECTS: readonly SampleProject[] = [
  {
    title: 'Scope web',
    status: 'ACTIVE',
    deadlineInDays: 20,
    subtasks: [
      { title: 'Revoir le design', status: 'DONE' },
      { title: 'Synchro avec sso google', status: 'TODO' },
      { title: 'Visu application apple', status: 'TODO' },
      { title: 'Système de checklist', status: 'TODO' },
    ],
  },
  { title: 'Scope mobile', status: 'IDEA', deadlineInDays: null, subtasks: [] },
  { title: 'Atelier garage', status: 'IDEA', deadlineInDays: null, subtasks: [] },
  {
    title: 'Voyage Japon',
    status: 'PAUSED',
    deadlineInDays: null,
    subtasks: [{ title: 'Billets', status: 'TODO' }],
  },
  {
    title: 'Prendre un VPS',
    status: 'DONE',
    deadlineInDays: -2,
    subtasks: [{ title: 'Comparer les offres', status: 'DONE' }],
  },
];
