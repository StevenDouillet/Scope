<script setup lang="ts">
import { computed } from 'vue';
import { t } from '@/i18n';
import type { CalendarEvent } from '@/services/api/calendarApi';
import { shortDayName } from '@/utils/date';
import { dateOf, dayLabel, eventsOn, eventTitle, startTime } from './calendarDays';

/** Mois en grille. Sur téléphone, les événements deviennent des points et se lisent dessous. */
const props = defineProps<{
  /** Jours affichés, par semaines entières. */
  days: readonly string[];
  /** Premier jour du mois affiché. */
  month: string;
  today: string;
  events: readonly CalendarEvent[];
  colorOf: (event: CalendarEvent) => string;
}>();
const emit = defineEmits<{ open: [event: CalendarEvent] }>();
const selected = defineModel<string>('selected', { required: true });

/** Événements lisibles dans une case ; au-delà, « +2 » ouvre le jour. */
const SHOWN = 3;

const cells = computed(() =>
  props.days.map((day) => {
    const events = eventsOn(props.events, day);
    // Une ligne de trop prend la place de « +1 » : autant montrer l'événement.
    const shown = events.length > SHOWN + 1 ? events.slice(0, SHOWN) : events;
    return {
      day,
      number: dateOf(day).getDate(),
      outside: day.slice(0, 7) !== props.month.slice(0, 7),
      shown,
      hidden: events.length - shown.length,
      label: `${dayLabel(day, props.today)}, ${t('calendar.eventCount', { count: events.length })}`,
    };
  }),
);
</script>

<template>
  <div class="month">
    <div v-for="day in days.slice(0, 7)" :key="day" class="month__weekday" aria-hidden="true">
      {{ shortDayName(dateOf(day)) }}
    </div>
    <div
      v-for="cell in cells"
      :key="cell.day"
      class="month__day"
      :class="{
        'month__day--outside': cell.outside,
        'month__day--selected': cell.day === selected,
        'month__day--today': cell.day === today,
      }"
      @click="selected = cell.day"
    >
      <button
        type="button"
        class="month__number tabular"
        :aria-label="cell.label"
        :aria-pressed="cell.day === selected"
        :aria-current="cell.day === today ? 'date' : undefined"
      >
        {{ cell.number }}
      </button>
      <button
        v-for="event in cell.shown"
        :key="event.sourceId + event.id"
        type="button"
        class="month__event"
        :class="{ 'month__event--all-day': event.allDay }"
        :style="{ '--event-color': colorOf(event) }"
        :title="eventTitle(event)"
        @click="emit('open', event)"
      >
        <small v-if="startTime(event, cell.day)" class="tabular">{{
          startTime(event, cell.day)
        }}</small><span>{{ eventTitle(event) }}</span>
      </button>
      <small v-if="cell.hidden" class="month__more">+{{ cell.hidden }}</small>
    </div>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.month {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  overflow: hidden;
  background: var(--card-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
}

.month__weekday {
  padding: $space-8;
  font-size: $font-size-12;
  color: var(--color-text-muted);
  text-align: center;
}

.month__day {
  display: flex;
  flex-direction: column;
  gap: $space-3;
  min-width: 0;
  min-height: $calendar-day-min-height;
  padding: $space-4;
  border-top: $border-width solid var(--color-border);
  cursor: pointer;

  // Trait entre les colonnes, sauf après le dimanche.
  &:not(:nth-child(7n)) {
    border-right: $border-width solid var(--color-border);
  }

  &:hover {
    background: var(--input-background);
  }

  &--outside {
    opacity: 0.45;
  }

  &--selected,
  &--selected:hover {
    background: var(--color-surface-raised);
  }
}

.month__number {
  align-self: flex-start;
  min-width: $calendar-number-size;
  height: $calendar-number-size;
  padding: 0 $space-4;
  font-size: $font-size-12;
  color: var(--color-text-secondary);
  background: none;
  border: 0;
  border-radius: $calendar-number-size;

  .month__day--today & {
    font-weight: $font-weight-bold;
    color: var(--color-primary-ink);
    background: var(--color-primary);
  }
}

.month__event {
  display: flex;
  align-items: center;
  gap: $space-4;
  min-width: 0;
  padding: $space-1 $space-6;
  font-size: $font-size-12;
  text-align: left;
  background: none;
  border: 0;
  border-left: $space-3 solid var(--event-color);
  border-radius: $radius-xs;

  span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  small {
    flex-shrink: 0;
    font-size: $font-size-11;
  }

  &--all-day {
    background: color-mix(in srgb, var(--event-color) 22%, transparent);
  }
}

.month__more {
  padding-left: $space-9;
  font-size: $font-size-11;
}

@include below($breakpoint-mobile) {
  .month__day {
    flex-flow: row wrap;
    align-content: flex-start;
    justify-content: center;
    min-height: $calendar-day-min-height-mobile;
  }

  .month__number {
    // Marges complétant la ligne : les points passent dessous et la pastille reste ronde.
    width: $calendar-number-size;
    margin-inline: calc(50% - #{$calendar-number-size} / 2);
    padding: 0;
    font-size: $font-size-14;
  }

  // Un point par événement : la case entière sélectionne le jour.
  .month__event {
    flex: none;
    width: $calendar-dot-size;
    height: $calendar-dot-size;
    padding: 0;
    pointer-events: none;
    background: var(--event-color);
    border: 0;
    border-radius: $radius-round;

    > * {
      display: none;
    }
  }

  .month__more {
    display: none;
  }
}
</style>
