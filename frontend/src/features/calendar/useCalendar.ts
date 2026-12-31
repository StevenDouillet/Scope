import { computed, ref } from 'vue';
import { useFreshData } from '@/composables/useFreshData';
import { usePanelData } from '@/composables/usePanelData';
import { calendarApi, type CalendarEvent, type CalendarSource } from '@/services/api/calendarApi';
import { colorVariable } from './calendarDays';

/**
 * Événements d'une période et calendriers suivis. Les événements déjà connus du serveur
 * s'affichent aussitôt ; les calendriers un peu anciens sont relus ensuite, à l'ouverture et
 * au retour sur l'onglet.
 *
 * @param period - Premier et dernier jour affichés ; un changement relit les événements.
 */
export function useCalendar(period: () => { from: string; to: string }) {
  /** `null` tant que les calendriers ne sont pas connus. */
  const sources = ref<CalendarSource[] | null>(null);
  const syncing = ref(false);
  const syncFailed = ref(false);

  const {
    data: events,
    failed,
    reload,
  } = usePanelData<CalendarEvent[]>(
    () => calendarApi.events(period().from, period().to),
    () => [period().from, period().to],
  );

  /** Relit ce que le serveur connaît déjà, sans interroger les calendriers d'origine. */
  async function refresh(): Promise<void> {
    sources.value = await calendarApi.sources();
    await reload();
  }

  async function sync(force = false): Promise<void> {
    if (syncing.value) return;
    syncing.value = true;
    try {
      // Un calendrier lent à répondre ne retarde pas l'affichage.
      sources.value ??= await calendarApi.sources();
      sources.value = await calendarApi.sync(force);
      syncFailed.value = false;
      await reload();
    } catch {
      syncFailed.value = true;
    } finally {
      syncing.value = false;
    }
  }
  useFreshData(() => sync());

  const byId = computed(() => new Map(sources.value?.map((source) => [source.id, source])));
  const sourceOf = (event: CalendarEvent): CalendarSource | undefined =>
    byId.value.get(event.sourceId);
  const colorOf = (event: CalendarEvent): string => colorVariable(sourceOf(event)?.color);

  return { events, failed, sources, syncing, syncFailed, sync, refresh, sourceOf, colorOf };
}
