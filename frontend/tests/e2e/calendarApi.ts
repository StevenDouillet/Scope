import type { Page } from '@playwright/test';
import { isoDateIn } from '../support/sampleTasks';

interface Source {
  id: string;
  name: string;
  color: string;
  visible: boolean;
  host: string;
  syncedAt: string;
  problem: string | null;
}

/**
 * Faux serveur du calendrier. Le lien « refused » est rejeté, comme un lien révoqué.
 *
 * @param connected - Vrai pour partir avec un calendrier déjà relié.
 */
export async function installCalendarApi(page: Page, connected = true): Promise<void> {
  const today = isoDateIn(0);
  let sources: Source[] = [];
  const add = (name: string, color: string): Source => {
    const source = {
      id: `s${String(sources.length + 1)}`,
      name,
      color,
      visible: true,
      host: 'calendar.google.com',
      syncedAt: new Date().toISOString(),
      problem: null,
    };
    sources.push(source);
    return source;
  };
  if (connected) add('Perso', 'BLUE');

  const allDay = { location: null, description: null, allDay: true, startsAt: null, endsAt: null };
  const events = () =>
    sources
      .filter((source) => source.visible)
      .flatMap(({ id }) => [
        {
          ...allDay,
          id: 'a',
          sourceId: id,
          title: `Vacances ${id}`,
          firstDay: today,
          lastDay: isoDateIn(1),
        },
        {
          id: 'b',
          sourceId: id,
          title: 'Point projet',
          location: 'https://meet.example.com/abc',
          description: 'Ordre du jour',
          allDay: false,
          startsAt: new Date(`${today}T23:00:00`).toISOString(),
          endsAt: new Date(`${today}T23:59:00`).toISOString(),
          firstDay: today,
          lastDay: today,
        },
      ]);

  await page.route('**/api/v1/calendar/events?**', (route) => route.fulfill({ json: events() }));
  await page.route('**/api/v1/calendar/sync?**', (route) => route.fulfill({ json: sources }));
  await page.route('**/api/v1/calendar/sources**', (route) => {
    const request = route.request();
    if (request.method() === 'GET') return route.fulfill({ json: sources });
    if (request.method() === 'POST') {
      const body = request.postDataJSON() as { name: string; color: string; url: string };
      if (body.url.includes('refused')) {
        return route.fulfill({
          status: 422,
          contentType: 'application/problem+json',
          json: { status: 422, title: 'Calendrier illisible', detail: 'Ce lien ne marche plus.' },
        });
      }
      return route.fulfill({ status: 201, json: add(body.name, body.color) });
    }
    const id = /\/sources\/([^/?]+)/.exec(request.url())?.[1];
    if (request.method() === 'DELETE') {
      sources = sources.filter((source) => source.id !== id);
      return route.fulfill({ status: 204 });
    }
    const source = sources.find((candidate) => candidate.id === id);
    if (source) Object.assign(source, request.postDataJSON());
    return route.fulfill({ json: source });
  });
}
