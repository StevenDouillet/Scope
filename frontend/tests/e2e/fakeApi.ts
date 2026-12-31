import type { Page } from '@playwright/test';
import { daysAgoMs, SAMPLE_JOBS } from '../support/sampleJobs';
import { SAMPLE_PROJECTS } from '../support/sampleProjects';
import { SAMPLE_FORECAST } from '../support/sampleForecast';
import { SAMPLE_SHORTCUTS } from '../support/sampleShortcuts';
import { createdAtOf, isoDateIn, SAMPLE_TASKS } from '../support/sampleTasks';

interface Tag {
  key: string;
  label: string;
}

interface FakeTask {
  id: string;
  title: string;
  status: string;
  priority: boolean;
  deadline: string | null;
  closed: boolean;
  position: number;
  tags: Tag[];
  createdAt: string;
  updatedAt: string;
}

interface FakeSubtask {
  id: string;
  title: string;
  status: string;
}

interface FakeProject {
  id: string;
  title: string;
  status: string;
  deadline: string | null;
  logo: string | null;
  closed: boolean;
  position: number;
  subtasks: FakeSubtask[];
  progress: { done: number; total: number; percent: number };
  tags: Tag[];
  createdAt: string;
  updatedAt: string;
}

interface FakeJob {
  id: string;
  company: string;
  role: string;
  url: string;
  notes: string;
  status: string;
  appliedAt: string | null;
  lastActivityAt: string;
  deadline: string | null;
  closed: boolean;
  position: number;
  createdAt: string;
  updatedAt: string;
}

/** Étiquettes connues du faux serveur (le vrai calcul est testé côté backend). */
const KNOWN_TAGS: Tag[] = [
  { key: 'tt', label: 'TT' },
  { key: 'kdo', label: 'Kdo' },
  { key: 'scope', label: 'Scope' },
];

const tagsOf = (title: string) =>
  KNOWN_TAGS.filter((tag) => title.toLowerCase().split(/\s+/).includes(tag.key));

const progressOf = (subtasks: FakeSubtask[]) => {
  const done = subtasks.filter((subtask) => subtask.status === 'DONE').length;
  return {
    done,
    total: subtasks.length,
    percent: subtasks.length ? (done / subtasks.length) * 100 : 0,
  };
};

const TASK_ORDER: Record<string, number> = { DOING: 0, TODO: 1, WAITING: 2, DONE: 3 };
const PROJECT_ORDER: Record<string, number> = { ACTIVE: 0, IDEA: 1, PAUSED: 2, DONE: 3 };

const JOB_ORDER: Record<string, number> = {
  OFFER: 0,
  INTERVIEW: 1,
  APPLIED: 2,
  WISHLIST: 3,
  REJECTED: 4,
};
const FOLLOW_UP_MS = 7 * 86_400_000;
const needsFollowUp = (job: FakeJob) =>
  (job.status === 'APPLIED' || job.status === 'INTERVIEW') &&
  Date.now() - Date.parse(job.lastActivityAt) >= FOLLOW_UP_MS;

const idOf = (url: string) => /\/(?:tasks|projects|job-applications)\/([^/?]+)/.exec(url)?.[1];

/**
 * Remplace l'API des tâches, des projets, des candidatures, des raccourcis et des étiquettes par un serveur en
 * mémoire, pour tester les pages de bout en bout sans backend.
 */
export async function installFakeApi(page: Page): Promise<void> {
  // Aucun appel réel à un site externe (icônes des raccourcis…) : l'image échoue
  // et l'initiale s'affiche, comme sans réseau.
  await page.route(/^https?:\/\/(?!localhost[:/])/, (route) => route.abort());

  let sequence = 0;
  const nextId = (prefix: string) => `${prefix}-new-${String(++sequence)}`;
  const nowIso = () => new Date(Date.now() + sequence).toISOString();

  const tasks: FakeTask[] = SAMPLE_TASKS.map((sample, index) => ({
    id: `task-${String(index)}`,
    title: sample.title,
    status: sample.status,
    priority: sample.priority,
    deadline: sample.deadlineInDays === null ? null : isoDateIn(sample.deadlineInDays),
    closed: sample.status === 'DONE',
    position: 0,
    tags: tagsOf(sample.title),
    createdAt: new Date(createdAtOf(index)).toISOString(),
    updatedAt: new Date(createdAtOf(index)).toISOString(),
  }));

  const projects: FakeProject[] = SAMPLE_PROJECTS.map((sample, index) => {
    const subtasks = sample.subtasks.map((subtask, position) => ({
      id: `project-${String(index)}-sub-${String(position)}`,
      ...subtask,
    }));
    return {
      id: `project-${String(index)}`,
      title: sample.title,
      status: sample.status,
      deadline: sample.deadlineInDays === null ? null : isoDateIn(sample.deadlineInDays),
      logo: null,
      closed: sample.status === 'DONE',
      position: 0,
      subtasks,
      progress: progressOf(subtasks),
      tags: tagsOf(sample.title),
      // Les plus anciens d'abord : ordre du jeu de données.
      createdAt: new Date(createdAtOf(SAMPLE_PROJECTS.length - index)).toISOString(),
      updatedAt: new Date(createdAtOf(0)).toISOString(),
    };
  });

  const jobs: FakeJob[] = SAMPLE_JOBS.map((sample, index) => {
    const lastActivityAt = new Date(daysAgoMs(sample.lastActivityDaysAgo)).toISOString();
    return {
      id: `job-${String(index)}`,
      company: sample.company,
      role: sample.role,
      url: sample.url,
      notes: sample.notes,
      status: sample.status,
      appliedAt:
        sample.appliedDaysAgo === null
          ? null
          : new Date(daysAgoMs(sample.appliedDaysAgo)).toISOString(),
      lastActivityAt,
      deadline: sample.deadlineInDays === null ? null : isoDateIn(sample.deadlineInDays),
      closed: sample.status === 'REJECTED',
      position: 0,
      createdAt: lastActivityAt,
      updatedAt: lastActivityAt,
    };
  });

  // Activation des modules, gardée en mémoire comme sur le compte.
  const modules = [
    'WEATHER',
    'CALENDAR',
    'TASKS',
    'PROJECTS',
    'JOB_SEARCH',
    'GARAGE',
    'ENERGY',
    'SHORTCUTS',
  ].map((id) => ({ id, enabled: true }));
  await page.route('**/api/v1/modules**', (route) => {
    const id = /\/modules\/([^/?]+)/.exec(route.request().url())?.[1];
    const target = modules.find((candidate) => candidate.id === id);
    if (target) target.enabled = (route.request().postDataJSON() as { enabled: boolean }).enabled;
    return route.fulfill({ json: modules });
  });

  let shortcuts = SAMPLE_SHORTCUTS.map((shortcut, index) => ({
    id: `shortcut-${String(index)}`,
    ...shortcut,
  }));

  await page.route('**/api/v1/shortcuts**', async (route) => {
    const request = route.request();
    if (request.method() === 'GET') return route.fulfill({ json: shortcuts });
    if (request.method() === 'POST') {
      const body = request.postDataJSON() as { name: string; url: string };
      const shortcut = {
        id: nextId('shortcut'),
        name: body.name,
        url: /^https?:\/\//.test(body.url) ? body.url : `https://${body.url}`,
      };
      shortcuts.push(shortcut);
      return route.fulfill({ status: 201, json: shortcut });
    }
    if (request.method() === 'PUT') {
      const { ids } = request.postDataJSON() as { ids: string[] };
      shortcuts = ids.flatMap((id) => shortcuts.filter((shortcut) => shortcut.id === id));
      return route.fulfill({ json: shortcuts });
    }
    const id = /\/shortcuts\/([^/?]+)/.exec(request.url())?.[1];
    shortcuts = shortcuts.filter((shortcut) => shortcut.id !== id);
    return route.fulfill({ status: 204 });
  });

  await page.route('**/api/v1/weather?**', (route) => route.fulfill({ json: SAMPLE_FORECAST }));
  await page.route('**/api/v1/weather/place?**', (route) =>
    route.fulfill({ json: { name: 'Paris', country: 'France' } }),
  );

  // Même règle que le serveur : éléments non clos, échéance à 31 jours au plus,
  // retards d'abord puis par titre.
  await page.route('**/api/v1/work-items/deadlines**', (route) => {
    const today = new URL(route.request().url()).searchParams.get('today') ?? isoDateIn(0);
    const daysFrom = (deadline: string) =>
      Math.round((Date.parse(deadline) - Date.parse(today)) / 86_400_000);
    const candidates = [
      ...tasks
        .filter((task) => task.status !== 'DONE')
        .map((task) => ({ type: 'TASK', id: task.id, title: task.title, deadline: task.deadline })),
      ...projects
        .filter((project) => project.status !== 'DONE')
        .map((project) => ({
          type: 'PROJECT',
          id: project.id,
          title: project.title,
          deadline: project.deadline,
        })),
      ...jobs
        .filter((job) => job.status !== 'REJECTED')
        .map((job) => ({
          type: 'JOB_APPLICATION',
          id: job.id,
          title: job.role ? `${job.company} · ${job.role}` : job.company,
          deadline: job.deadline,
        })),
    ];
    const json = candidates
      .flatMap((item) =>
        item.deadline ? [{ ...item, deadline: item.deadline, days: daysFrom(item.deadline) }] : [],
      )
      .filter((item) => item.days <= 31)
      .sort((a, b) => a.days - b.days || a.title.localeCompare(b.title));
    return route.fulfill({ json });
  });

  // Même calcul que le serveur : décompte par type et par statut.
  await page.route('**/api/v1/work-items/stats', (route) => {
    const statsOf = (
      type: string,
      statuses: string[],
      items: { status: string }[],
      closed: string,
    ) => ({
      type,
      total: items.length,
      open: items.filter((item) => item.status !== closed).length,
      byStatus: Object.fromEntries(
        statuses.map((status) => [status, items.filter((item) => item.status === status).length]),
      ),
    });
    return route.fulfill({
      json: [
        statsOf('TASK', ['TODO', 'DOING', 'WAITING', 'DONE'], tasks, 'DONE'),
        statsOf('PROJECT', ['IDEA', 'ACTIVE', 'PAUSED', 'DONE'], projects, 'DONE'),
        statsOf(
          'JOB_APPLICATION',
          ['WISHLIST', 'APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED'],
          jobs,
          'REJECTED',
        ),
      ],
    });
  });

  await page.route('**/api/v1/work-items/order', (route) => {
    const { type, ids } = route.request().postDataJSON() as { type: string; ids: string[] };
    const items = type === 'TASK' ? tasks : type === 'PROJECT' ? projects : jobs;
    for (const item of items) {
      const index = ids.indexOf(item.id);
      if (index !== -1) item.position = index + 1;
    }
    return route.fulfill({ status: 204 });
  });

  await page.route('**/api/v1/work-items/tags', (route) =>
    route.fulfill({
      json: KNOWN_TAGS.map((tag) => ({
        ...tag,
        count: [...tasks, ...projects].filter((item) => item.tags.some((t) => t.key === tag.key))
          .length,
      })).filter((tag) => tag.count > 0),
    }),
  );

  await page.route('**/api/v1/tasks**', async (route) => {
    const request = route.request();
    if (request.method() === 'GET') {
      return route.fulfill({
        json: [...tasks].sort(
          (a, b) =>
            (TASK_ORDER[a.status] ?? 0) - (TASK_ORDER[b.status] ?? 0) ||
            a.position - b.position ||
            Number(b.priority) - Number(a.priority) ||
            b.createdAt.localeCompare(a.createdAt),
        ),
      });
    }
    if (request.method() === 'POST') {
      const body = request.postDataJSON() as {
        title: string;
        priority: boolean;
        status: string;
      };
      const now = nowIso();
      const task: FakeTask = {
        id: nextId('task'),
        title: body.title,
        status: body.status,
        priority: body.priority,
        deadline: null,
        closed: false,
        position: 0,
        tags: tagsOf(body.title),
        createdAt: now,
        updatedAt: now,
      };
      tasks.push(task);
      return route.fulfill({ status: 201, json: task });
    }
    const task = tasks.find((candidate) => candidate.id === idOf(request.url()));
    if (!task)
      return route.fulfill({ status: 404, json: { title: 'Élément introuvable', status: 404 } });
    if (request.method() === 'PUT') {
      const body = request.postDataJSON() as Pick<
        FakeTask,
        'title' | 'status' | 'priority' | 'deadline'
      >;
      Object.assign(task, body, { closed: body.status === 'DONE', tags: tagsOf(body.title) });
      return route.fulfill({ json: task });
    }
    tasks.splice(tasks.indexOf(task), 1);
    return route.fulfill({ status: 204 });
  });

  await page.route('**/api/v1/projects**', async (route) => {
    const request = route.request();
    if (request.method() === 'GET') {
      return route.fulfill({
        json: [...projects].sort(
          (a, b) =>
            (PROJECT_ORDER[a.status] ?? 0) - (PROJECT_ORDER[b.status] ?? 0) ||
            a.position - b.position ||
            b.createdAt.localeCompare(a.createdAt),
        ),
      });
    }
    if (request.method() === 'POST') {
      const body = request.postDataJSON() as { title: string; status: string };
      const now = nowIso();
      const project: FakeProject = {
        id: nextId('project'),
        title: body.title,
        status: body.status,
        deadline: null,
        logo: null,
        closed: false,
        position: 0,
        subtasks: [],
        progress: progressOf([]),
        tags: tagsOf(body.title),
        createdAt: now,
        updatedAt: now,
      };
      projects.push(project);
      return route.fulfill({ status: 201, json: project });
    }
    const project = projects.find((candidate) => candidate.id === idOf(request.url()));
    if (!project)
      return route.fulfill({ status: 404, json: { title: 'Élément introuvable', status: 404 } });
    if (request.url().endsWith('/logo')) {
      project.logo =
        request.method() === 'PUT' ? (request.postDataJSON() as { logo: string }).logo : null;
      return route.fulfill({ json: project });
    }
    if (request.method() === 'PUT') {
      const body = request.postDataJSON() as {
        title: string;
        status: string;
        deadline: string | null;
        subtasks: { id: string | null; title: string; status: string }[];
      };
      const subtasks = body.subtasks.map((subtask) => ({
        ...subtask,
        id: subtask.id ?? nextId('sub'),
      }));
      Object.assign(project, body, {
        subtasks,
        progress: progressOf(subtasks),
        closed: body.status === 'DONE',
        tags: tagsOf(body.title),
      });
      return route.fulfill({ json: project });
    }
    projects.splice(projects.indexOf(project), 1);
    return route.fulfill({ status: 204 });
  });

  await page.route('**/api/v1/job-applications**', async (route) => {
    const request = route.request();
    const now = nowIso();
    if (request.method() === 'GET') {
      return route.fulfill({
        json: [...jobs].sort(
          (a, b) =>
            (JOB_ORDER[a.status] ?? 0) - (JOB_ORDER[b.status] ?? 0) ||
            a.position - b.position ||
            Number(needsFollowUp(b)) - Number(needsFollowUp(a)) ||
            b.lastActivityAt.localeCompare(a.lastActivityAt),
        ),
      });
    }
    if (request.method() === 'POST' && !request.url().endsWith('/follow-ups')) {
      const body = request.postDataJSON() as {
        company: string;
        role: string;
        url: string;
        status: string;
      };
      const job: FakeJob = {
        id: nextId('job'),
        company: body.company,
        role: body.role,
        url: body.url && !/^[a-z]+:\/\//i.test(body.url) ? `https://${body.url}` : body.url,
        notes: '',
        status: body.status,
        appliedAt: body.status === 'WISHLIST' ? null : now,
        lastActivityAt: now,
        deadline: null,
        closed: body.status === 'REJECTED',
        position: 0,
        createdAt: now,
        updatedAt: now,
      };
      jobs.push(job);
      return route.fulfill({ status: 201, json: job });
    }
    const job = jobs.find((candidate) => candidate.id === idOf(request.url()));
    if (!job)
      return route.fulfill({ status: 404, json: { title: 'Élément introuvable', status: 404 } });
    if (request.method() === 'POST') {
      job.lastActivityAt = now;
      return route.fulfill({ json: job });
    }
    if (request.method() === 'PUT') {
      const body = request.postDataJSON() as Pick<
        FakeJob,
        'company' | 'role' | 'url' | 'notes' | 'status' | 'deadline'
      >;
      if (body.status !== job.status) {
        job.lastActivityAt = now;
        job.appliedAt ??= body.status === 'WISHLIST' ? null : now;
      }
      Object.assign(job, body, { closed: body.status === 'REJECTED' });
      return route.fulfill({ json: job });
    }
    jobs.splice(jobs.indexOf(job), 1);
    return route.fulfill({ status: 204 });
  });
}
