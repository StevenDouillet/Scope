import type { Page } from '@playwright/test';
import { createdAtOf, isoDateIn, SAMPLE_TASKS } from '../support/sampleTasks';

interface FakeTask {
  id: string;
  title: string;
  status: string;
  priority: boolean;
  deadline: string | null;
  closed: boolean;
  tags: { key: string; label: string }[];
  createdAt: string;
  updatedAt: string;
}

/** Étiquettes connues du faux serveur (le vrai calcul est testé côté backend). */
const KNOWN_TAGS = [
  { key: 'tt', label: 'TT' },
  { key: 'kdo', label: 'Kdo' },
];

const tagsOf = (title: string) =>
  KNOWN_TAGS.filter((tag) => title.toLowerCase().split(/\s+/).includes(tag.key));

const ORDER: Record<string, number> = { DOING: 0, TODO: 1, WAITING: 2, DONE: 3 };

/**
 * Remplace l'API des tâches par un serveur en mémoire, pour tester la page de
 * bout en bout sans backend.
 */
export async function installFakeTasksApi(page: Page): Promise<void> {
  let sequence = 0;
  const tasks: FakeTask[] = SAMPLE_TASKS.map((sample, index) => ({
    id: `task-${String(index)}`,
    title: sample.title,
    status: sample.status,
    priority: sample.priority,
    deadline: sample.deadlineInDays === null ? null : isoDateIn(sample.deadlineInDays),
    closed: sample.status === 'DONE',
    tags: tagsOf(sample.title),
    createdAt: new Date(createdAtOf(index)).toISOString(),
    updatedAt: new Date(createdAtOf(index)).toISOString(),
  }));

  const sorted = () =>
    [...tasks].sort(
      (a, b) =>
        (ORDER[a.status] ?? 0) - (ORDER[b.status] ?? 0) ||
        Number(b.priority) - Number(a.priority) ||
        b.createdAt.localeCompare(a.createdAt),
    );

  await page.route('**/api/v1/work-items/tags', (route) =>
    route.fulfill({
      json: KNOWN_TAGS.map((tag) => ({
        ...tag,
        count: tasks.filter((task) => task.tags.some((t) => t.key === tag.key)).length,
      })).filter((tag) => tag.count > 0),
    }),
  );

  await page.route('**/api/v1/tasks**', async (route) => {
    const request = route.request();
    const id = /\/tasks\/([^/?]+)/.exec(request.url())?.[1];
    if (request.method() === 'GET') return route.fulfill({ json: sorted() });
    if (request.method() === 'POST') {
      const body = request.postDataJSON() as { title: string; priority: boolean };
      const now = new Date(Date.now() + sequence++).toISOString();
      const task: FakeTask = {
        id: `new-${String(sequence)}`,
        title: body.title,
        status: 'TODO',
        priority: body.priority,
        deadline: null,
        closed: false,
        tags: tagsOf(body.title),
        createdAt: now,
        updatedAt: now,
      };
      tasks.push(task);
      return route.fulfill({ status: 201, json: task });
    }
    const task = tasks.find((candidate) => candidate.id === id);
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
}
