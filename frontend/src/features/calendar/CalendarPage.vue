<script setup lang="ts">
import { computed, ref } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import AppCard from '@/components/ui/AppCard.vue';
import PageSkeleton from '@/components/ui/PageSkeleton.vue';
import { useNow } from '@/composables/useNow';
import { t } from '@/i18n';
import type { CalendarColor, CalendarEvent, CalendarSource } from '@/services/api/calendarApi';
import { useToastStore } from '@/stores/toast';
import { localIsoDate } from '@/utils/date';
import { dayLabel, eventsOn, monthGrid, monthLabel, monthStart } from './calendarDays';
import EventDialog from './EventDialog.vue';
import EventList from './EventList.vue';
import MonthGrid from './MonthGrid.vue';
import SourceDialog from './SourceDialog.vue';
import SourcesCard from './SourcesCard.vue';
import { useCalendar } from './useCalendar';

/** Page Calendrier : le mois, le jour choisi et les calendriers suivis. */

const toast = useToastStore();
const now = useNow();
const today = computed(() => localIsoDate(now.value));

const selected = ref(today.value);
const month = ref(monthStart(today.value));
const days = computed(() => monthGrid(month.value));

const { events, failed, sources, syncing, syncFailed, sync, refresh, sourceOf, colorOf } =
  useCalendar(() => ({ from: days.value[0] ?? month.value, to: days.value.at(-1) ?? month.value }));
const dayEvents = computed(() => eventsOn(events.value ?? [], selected.value));

/** Change de mois ; le jour choisi suit, pour que la liste corresponde à la grille. */
function goTo(target: string): void {
  month.value = monthStart(target);
  selected.value = target;
}
function shift(offset: number): void {
  const first = monthStart(month.value, offset);
  goTo(first === monthStart(today.value) ? today.value : first);
}

async function syncNow(): Promise<void> {
  await sync(true);
  const problem = syncFailed.value || sources.value?.some((source) => source.problem);
  toast.notify(problem ? t('calendar.syncProblem') : t('calendar.synced'));
}

const opened = ref<CalendarEvent | null>(null);
/** Fenêtre d'ajout (`new`) ou de modification d'un calendrier. */
const editing = ref<CalendarSource | 'new' | null>(null);

const COLOR_ORDER: readonly CalendarColor[] = ['BLUE', 'GREEN', 'VIOLET', 'YELLOW', 'PINK', 'RED'];
/** Première couleur encore libre, pour distinguer les calendriers sans y penser. */
const suggestedColor = computed<CalendarColor>(
  () =>
    COLOR_ORDER.find((color) => !sources.value?.some((source) => source.color === color)) ?? 'BLUE',
);

/** Relit la page après un changement ; en cas d'échec, l'affichage précédent reste. */
async function refreshQuietly(): Promise<void> {
  await refresh().catch(() => {
    toast.notify(t('calendar.loadError'));
  });
}

async function onSaved(): Promise<void> {
  editing.value = null;
  toast.notify(t('common.saved'));
  await refreshQuietly();
}
</script>

<template>
  <PageHeader :title="t('calendar.title')" :description="t('calendar.description')">
    <template v-if="sources?.length" #actions>
      <button type="button" :disabled="syncing" @click="syncNow">
        {{ syncing ? t('calendar.syncing') : t('calendar.sync') }}
      </button>
    </template>
  </PageHeader>

  <div v-if="(failed && !events) || (syncFailed && !sources)" class="box empty" role="alert">
    {{ t('calendar.loadError') }}
  </div>
  <PageSkeleton v-else-if="!sources || !events" variant="tiles" />
  <div v-else-if="!sources.length" class="box empty calendar__empty">
    <p>{{ t('calendar.empty') }}</p>
    <button type="button" class="primary" @click="editing = 'new'">
      ＋ {{ t('calendar.addSource') }}
    </button>
  </div>
  <div v-else class="calendar">
    <section>
      <div class="calendar__bar">
        <h2 aria-live="polite">{{ monthLabel(month) }}</h2>
        <button type="button" @click="goTo(today)">{{ t('calendar.today') }}</button>
        <button type="button" :aria-label="t('calendar.previous')" @click="shift(-1)">‹</button>
        <button type="button" :aria-label="t('calendar.next')" @click="shift(1)">›</button>
      </div>
      <MonthGrid
        v-model:selected="selected"
        :days="days"
        :month="month"
        :today="today"
        :events="events"
        :color-of="colorOf"
        @open="opened = $event"
      />
    </section>
    <aside class="calendar__side">
      <AppCard :title="dayLabel(selected, today)">
        <EventList
          v-if="dayEvents.length"
          :events="dayEvents"
          :day="selected"
          :color-of="colorOf"
          @open="opened = $event"
        />
        <p v-else class="empty">{{ t('calendar.nothing') }}</p>
      </AppCard>
      <SourcesCard
        :sources="sources"
        @add="editing = 'new'"
        @edit="editing = $event"
        @changed="refreshQuietly"
      />
    </aside>
  </div>

  <EventDialog
    v-if="opened"
    :event="opened"
    :source="sourceOf(opened)"
    :today="today"
    @close="opened = null"
  />
  <SourceDialog
    v-if="editing"
    :source="editing === 'new' ? undefined : editing"
    :suggested-color="suggestedColor"
    @saved="onSaved"
    @close="editing = null"
  />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.calendar {
  display: grid;
  grid-template-columns: minmax(0, 1fr) $calendar-side-width;
  gap: $space-16;
  align-items: start;

  @include below($breakpoint-split) {
    grid-template-columns: minmax(0, 1fr);
  }
}

.calendar__bar {
  display: flex;
  align-items: center;
  gap: $space-8;
  margin-bottom: $space-12;

  h2 {
    margin: 0 auto 0 0;
  }
}

.calendar__side {
  display: grid;
  gap: $space-16;
  min-width: 0;
}

.calendar__empty p {
  max-width: 520px;
  margin: 0 auto $space-16;
}
</style>
