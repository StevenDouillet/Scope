<script setup lang="ts">
import { reactive } from 'vue';
import FormModal from '@/components/form/FormModal.vue';
import TextField from '@/components/form/TextField.vue';
import { t } from '@/i18n';
import { calendarApi, type CalendarColor, type CalendarSource } from '@/services/api/calendarApi';
import { colorVariable } from './calendarDays';

/** Ajoute un calendrier par son lien, ou change son nom et sa couleur. */
const props = defineProps<{ source?: CalendarSource; suggestedColor: CalendarColor }>();
const emit = defineEmits<{ saved: []; close: [] }>();

const COLORS = ['VIOLET', 'BLUE', 'GREEN', 'YELLOW', 'RED', 'PINK'] as const;
const COLOR_LABELS = {
  VIOLET: 'calendar.color.violet',
  BLUE: 'calendar.color.blue',
  GREEN: 'calendar.color.green',
  YELLOW: 'calendar.color.yellow',
  RED: 'calendar.color.red',
  PINK: 'calendar.color.pink',
} as const;

const GUIDES = [
  {
    title: 'calendar.guide.google',
    steps: ['calendar.guide.google1', 'calendar.guide.google2', 'calendar.guide.google3'],
    warning: 'calendar.guide.googleWarning',
  },
  {
    title: 'calendar.guide.iphone',
    steps: ['calendar.guide.iphone1', 'calendar.guide.iphone2', 'calendar.guide.iphone3'],
    warning: 'calendar.guide.iphoneWarning',
  },
] as const;

const { source } = props;
const draft = reactive({
  name: source?.name ?? null,
  color: source?.color ?? props.suggestedColor,
  url: null as string | null,
});

async function save(): Promise<void> {
  const name = draft.name ?? '';
  if (source) {
    await calendarApi.updateSource(source.id, {
      name,
      color: draft.color,
      visible: source.visible,
    });
  } else {
    await calendarApi.addSource({ name, color: draft.color, url: draft.url ?? '' });
  }
}

const remove = source && {
  confirm: t('calendar.confirmRemove', { name: source.name }),
  run: () => calendarApi.removeSource(source.id),
};
</script>

<template>
  <FormModal
    :title="source ? t('calendar.editSource') : t('calendar.addSource')"
    :save="save"
    :remove="remove"
    @saved="emit('saved')"
    @close="emit('close')"
  >
    <TextField v-model="draft.name" required :maxlength="100" :label="t('calendar.name')" />
    <template v-if="!source">
      <TextField
        v-model="draft.url"
        required
        :maxlength="2000"
        :label="t('calendar.link')"
        placeholder="https://… / webcal://…"
      />
      <details v-for="guide in GUIDES" :key="guide.title" class="guide">
        <summary>{{ t(guide.title) }}</summary>
        <ol>
          <li v-for="step in guide.steps" :key="step">{{ t(step) }}</li>
        </ol>
        <small>{{ t(guide.warning) }}</small>
      </details>
    </template>
    <fieldset class="colors">
      <legend>{{ t('calendar.colorLabel') }}</legend>
      <label
        v-for="color in COLORS"
        :key="color"
        class="colors__choice"
        :style="{ '--event-color': colorVariable(color) }"
        :title="t(COLOR_LABELS[color])"
      >
        <input v-model="draft.color" type="radio" name="calendar-color" :value="color" />
        <span class="visually-hidden">{{ t(COLOR_LABELS[color]) }}</span>
      </label>
    </fieldset>
  </FormModal>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.guide {
  padding: $space-9 $space-12;
  background: var(--input-background);
  border-radius: $radius-md;

  summary {
    cursor: pointer;
  }

  ol {
    display: grid;
    gap: $space-6;
    margin: $space-10 0;
    padding-left: $space-18;
    color: var(--color-text-secondary);
  }
}

.colors {
  display: flex;
  gap: $space-10;
  margin: 0;
  padding: 0;
  border: 0;

  legend {
    margin-bottom: $space-6;
    padding: 0;
    font-size: $font-size-12;
    color: var(--color-text-secondary);
  }
}

.colors__choice input {
  appearance: none;
  display: block;
  width: $calendar-swatch-size;
  height: $calendar-swatch-size;
  margin: 0;
  padding: 0;
  cursor: pointer;
  background: var(--event-color);
  border: 0;
  border-radius: $radius-round;

  &:checked,
  &:focus-visible {
    outline: $space-2 solid var(--event-color);
    outline-offset: $space-3;
  }
}
</style>
