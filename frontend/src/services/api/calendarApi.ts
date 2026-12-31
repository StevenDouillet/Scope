import { http } from './httpClient';

export type CalendarColor = 'VIOLET' | 'BLUE' | 'GREEN' | 'YELLOW' | 'RED' | 'PINK';

/** Calendrier externe suivi en lecture seule. Son lien, secret, n'est jamais renvoyé. */
export interface CalendarSource {
  id: string;
  name: string;
  color: CalendarColor;
  visible: boolean;
  /** Site qui fournit le calendrier. */
  host: string;
  /** Dernière lecture réussie. */
  syncedAt: string;
  /** Message si la dernière lecture a échoué. */
  problem: string | null;
}

/** Événement, ou une occurrence d'une série répétée. */
export interface CalendarEvent {
  id: string;
  sourceId: string;
  title: string | null;
  location: string | null;
  description: string | null;
  allDay: boolean;
  /** Absents pour une journée entière. */
  startsAt: string | null;
  endsAt: string | null;
  /** Jours `AAAA-MM-JJ` dans le fuseau de l'appareil, bornes incluses. */
  firstDay: string;
  lastDay: string;
}

export type SourceChanges = Pick<CalendarSource, 'name' | 'color' | 'visible'>;

const zone = (): string => Intl.DateTimeFormat().resolvedOptions().timeZone;

export const calendarApi = {
  /** Événements des calendriers affichés, triés par le serveur ; bornes incluses. */
  events: (from: string, to: string) =>
    http.get<CalendarEvent[]>('/calendar/events', { query: { from, to, zone: zone() } }),

  sources: () => http.get<CalendarSource[]>('/calendar/sources'),
  /** Le serveur lit le lien aussitôt et refuse celui qui ne marche pas. */
  addSource: (draft: { name: string; color: CalendarColor; url: string }) =>
    http.post<CalendarSource>('/calendar/sources', draft),
  updateSource: (id: string, changes: SourceChanges) =>
    http.put<CalendarSource>(`/calendar/sources/${id}`, changes),
  removeSource: (id: string) => http.delete(`/calendar/sources/${id}`),

  /** Relit les calendriers qui datent un peu ; `force` relit aussi les récents. */
  sync: (force: boolean) =>
    http.post<CalendarSource[]>('/calendar/sync', undefined, { query: { force } }),
};
