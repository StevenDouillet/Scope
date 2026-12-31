<script setup lang="ts">
import { computed, ref } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import { t } from '@/i18n';
import type { CalendarEvent } from '@/services/api/calendarApi';
import { localIsoDate } from '@/utils/date';
import { addDays, dayLabel, eventsOn } from './calendarDays';
import EventDialog from './EventDialog.vue';
import EventList from './EventList.vue';
import { useCalendar } from './useCalendar';

/** Agenda des sept prochains jours sur la vue d'ensemble, limité aux premiers événements. */
const props = defineProps<{ now: Date }>();

const DAYS = 7;
const MAX_EVENTS = 6;

const today = computed(() => localIsoDate(props.now));
const { events, sources, sourceOf, colorOf } = useCalendar(() => ({
  from: today.value,
  to: addDays(today.value, DAYS - 1),
}));
const opened = ref<CalendarEvent | null>(null);

/** Un événement terminé aujourd'hui n'est plus « à venir ». */
const isOver = (event: CalendarEvent): boolean =>
  event.endsAt !== null && Date.parse(event.endsAt) < props.now.getTime();

const agenda = computed(() => {
  const upcoming = (events.value ?? []).filter((event) => !isOver(event));
  let left = MAX_EVENTS;
  return Array.from({ length: DAYS }, (_, index) => addDays(today.value, index)).flatMap((day) => {
    // Un événement de plusieurs jours n'est montré qu'une fois, le premier jour de l'agenda.
    const list = eventsOn(upcoming, day)
      .filter((event) => event.firstDay === day || day === today.value)
      .slice(0, left);
    left -= list.length;
    return list.length ? [{ day, events: list }] : [];
  });
});
</script>

<template>
  <AppCard v-if="sources" :title="t('calendar.title')" :subtitle="t('calendar.next7')">
    <template #actions>
      <button type="button" @click="$router.push({ name: 'calendar' })">
        {{ sources.length ? t('calendar.open') : t('calendar.connect') }} →
      </button>
    </template>
    <div v-for="group in agenda" :key="group.day" class="agenda__day">
      <h3>{{ dayLabel(group.day, today) }}</h3>
      <EventList
        :events="group.events"
        :day="group.day"
        :color-of="colorOf"
        @open="opened = $event"
      />
    </div>
    <p v-if="!agenda.length" class="empty">
      {{ sources.length ? t('calendar.nothingSoon') : t('calendar.noSource') }}
    </p>
  </AppCard>
  <EventDialog
    v-if="opened"
    :event="opened"
    :source="sourceOf(opened)"
    :today="today"
    @close="opened = null"
  />
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.agenda__day + .agenda__day {
  margin-top: $space-14;
}

h3 {
  margin: 0 0 $space-8;
  font-size: $font-size-12;
  color: var(--color-text-muted);
}
</style>
