<script setup lang="ts">
import { computed } from 'vue';
import AppModal from '@/components/ui/AppModal.vue';
import type { CalendarEvent, CalendarSource } from '@/services/api/calendarApi';
import { colorVariable, dayLabel, eventTitle, timeText } from './calendarDays';
import { splitLinks } from './links';

/** Détail d'un événement, en lecture seule. */
const props = defineProps<{ event: CalendarEvent; source?: CalendarSource; today: string }>();
const emit = defineEmits<{ close: [] }>();

const lines = computed(() => {
  const { event, today } = props;
  const day = (iso: string) => `${dayLabel(iso, today)} · ${timeText(event, iso)}`;
  if (event.firstDay === event.lastDay) return [day(event.firstDay)];
  return event.allDay
    ? [`${dayLabel(event.firstDay, today)} → ${dayLabel(event.lastDay, today)}`]
    : [day(event.firstDay), day(event.lastDay)];
});
const texts = computed(() =>
  [props.event.location, props.event.description].flatMap((text) =>
    text ? [splitLinks(text)] : [],
  ),
);
</script>

<template>
  <AppModal :title="eventTitle(event)" @close="emit('close')">
    <div class="event" :style="{ '--event-color': colorVariable(source?.color) }">
      <p v-for="line in lines" :key="line" class="event__when">{{ line }}</p>
      <p v-for="(parts, index) in texts" :key="index" class="event__text">
        <template v-for="(part, position) in parts" :key="position">
          <a v-if="part.link" :href="part.text" target="_blank" rel="noopener noreferrer">{{
            part.text
          }}</a>
          <template v-else>{{ part.text }}</template>
        </template>
      </p>
      <small v-if="source" class="event__source">{{ source.name }}</small>
    </div>
  </AppModal>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.event {
  display: grid;
  gap: $space-10;
  padding-left: $space-14;
  border-left: $space-3 solid var(--event-color);

  p {
    margin: 0;
  }
}

.event__when {
  font-weight: $font-weight-semibold;
}

.event__text {
  overflow-wrap: anywhere;
  white-space: pre-line;
  color: var(--color-text-secondary);

  a {
    color: var(--color-primary-light);
  }
}
</style>
