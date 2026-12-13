/**
 * Jeu de projets commun aux tests e2e et à la comparaison visuelle.
 * Les échéances sont relatives au jour du test.
 */
export interface SampleProject {
  title: string;
  status: 'IDEA' | 'ACTIVE' | 'PAUSED' | 'DONE';
  deadlineInDays: number | null;
  subtasks: { title: string; done: boolean }[];
}

export const SAMPLE_PROJECTS: readonly SampleProject[] = [
  {
    title: 'Scope web',
    status: 'ACTIVE',
    deadlineInDays: 20,
    subtasks: [
      { title: 'Revoir le design', done: true },
      { title: 'Synchro avec sso google', done: false },
      { title: 'Visu application apple', done: false },
      { title: 'Système de checklist', done: false },
    ],
  },
  { title: 'Scope mobile', status: 'IDEA', deadlineInDays: null, subtasks: [] },
  { title: 'Atelier garage', status: 'IDEA', deadlineInDays: null, subtasks: [] },
  {
    title: 'Voyage Japon',
    status: 'PAUSED',
    deadlineInDays: null,
    subtasks: [{ title: 'Billets', done: false }],
  },
  {
    title: 'Prendre un VPS',
    status: 'DONE',
    deadlineInDays: -2,
    subtasks: [{ title: 'Comparer les offres', done: true }],
  },
];
