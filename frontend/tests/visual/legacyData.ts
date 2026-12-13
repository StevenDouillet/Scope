import { daysAgoMs, SAMPLE_JOBS } from '../support/sampleJobs';
import { SAMPLE_PROJECTS } from '../support/sampleProjects';
import { SAMPLE_SHORTCUTS } from '../support/sampleShortcuts';
import { createdAtOf, isoDateIn, SAMPLE_TASKS } from '../support/sampleTasks';

const deadlineOf = (days: number | null) => (days === null ? null : isoDateIn(days));

/**
 * Données de l'ancienne extension (`chrome.storage.sync`, listes découpées
 * `<clé>_n` / `<clé>_0`) équivalentes au faux serveur des tests e2e.
 */
export function legacySyncData(): Record<string, unknown> {
  const tasks = SAMPLE_TASKS.map((task, index) => ({
    id: `task-${String(index)}`,
    text: task.title,
    status: task.status.toLowerCase(),
    prio: task.priority,
    created: createdAtOf(index),
    deadline: deadlineOf(task.deadlineInDays),
  }));
  const projects = SAMPLE_PROJECTS.map((project, index) => ({
    id: `project-${String(index)}`,
    text: project.title,
    status: project.status.toLowerCase(),
    subtasks: project.subtasks.map((subtask, position) => ({
      id: `project-${String(index)}-sub-${String(position)}`,
      text: subtask.title,
      done: subtask.done,
    })),
    created: createdAtOf(SAMPLE_PROJECTS.length - index),
    deadline: deadlineOf(project.deadlineInDays),
  }));
  const jobs = SAMPLE_JOBS.map((job, index) => ({
    id: `job-${String(index)}`,
    company: job.company,
    role: job.role,
    url: job.url,
    status: job.status.toLowerCase(),
    appliedAt: job.appliedDaysAgo === null ? null : daysAgoMs(job.appliedDaysAgo),
    updated: daysAgoMs(job.lastActivityDaysAgo),
    notes: job.notes,
    created: daysAgoMs(job.lastActivityDaysAgo),
    deadline: deadlineOf(job.deadlineInDays),
  }));
  return {
    hb_tasks_n: 1,
    hb_tasks_0: tasks,
    hb_projects_n: 1,
    hb_projects_0: projects,
    hb_jobs_n: 1,
    hb_jobs_0: jobs,
    hb_shortcuts_n: 1,
    hb_shortcuts_0: SAMPLE_SHORTCUTS.map((shortcut, index) => ({
      id: `shortcut-${String(index)}`,
      ...shortcut,
    })),
  };
}
