<script setup lang="ts">
import type { CalendarEvent } from '@/services/api/calendarApi';
import { eventTitle, timeText } from './calendarDays';

/** Événements d'un jour : heure, titre et lieu, à la couleur de leur calendrier. */
defineProps<{
  events: readonly CalendarEvent[];
  day: string;
  colorOf: (event: CalendarEvent) => string;
}>();
const emit = defineEmits<{ open: [event: CalendarEvent] }>();
</script>

<template>
  <ul class="events">
    <li v-for="event in events" :key="event.sourceId + event.id">
      <button
        type="button"
        class="events__item"
        :style="{ '--event-color': colorOf(event) }"
        @click="emit('open', event)"
      >
        <small class="tabular">{{ timeText(event, day) }}</small>
        <b>{{ eventTitle(event) }}</b>
        <small v-if="event.location" class="events__place">{{ event.location }}</small>
      </button>
    </li>
  </ul>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.events {
  display: grid;
  gap: $space-8;
  margin: 0;
  padding: 0;
  list-style: none;
}

.events__item {
  display: grid;
  gap: $space-2;
  width: 100%;
  padding: $space-8 $space-12;
  text-align: left;
  background: var(--input-background);
  border-left: $space-3 solid var(--event-color);

  b {
    overflow-wrap: anywhere;
    font-weight: $font-weight-semibold;
  }
}

.events__place {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
