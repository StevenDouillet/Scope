<script setup lang="ts">
import { ref } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import SwitchToggle from '@/components/ui/SwitchToggle.vue';
import { intlLocale, t } from '@/i18n';
import { calendarApi, type CalendarSource } from '@/services/api/calendarApi';
import { useToastStore } from '@/stores/toast';
import { colorVariable } from './calendarDays';

/** Calendriers suivis : affichage, état de la synchronisation et modification. */
defineProps<{ sources: readonly CalendarSource[] }>();
const emit = defineEmits<{
  add: [];
  edit: [source: CalendarSource];
  /** L'affichage d'un calendrier a changé : la page se recharge. */
  changed: [];
}>();

const toast = useToastStore();
/** Calendrier dont le changement d'affichage est en cours. */
const saving = ref<string | null>(null);

const syncedText = (source: CalendarSource): string =>
  t('calendar.syncedAt', {
    date: new Date(source.syncedAt).toLocaleString(intlLocale(), {
      day: 'numeric',
      month: 'short',
      hour: '2-digit',
      minute: '2-digit',
    }),
  });

async function toggle(source: CalendarSource, visible: boolean): Promise<void> {
  saving.value = source.id;
  try {
    await calendarApi.updateSource(source.id, {
      name: source.name,
      color: source.color,
      visible,
    });
    emit('changed');
  } catch {
    toast.notify(t('common.saveError'));
  } finally {
    saving.value = null;
  }
}
</script>

<template>
  <AppCard :title="t('calendar.sources')">
    <template #actions>
      <button type="button" @click="emit('add')">＋ {{ t('calendar.add') }}</button>
    </template>
    <div v-for="source in sources" :key="source.id" class="line source">
      <i class="source__dot" :style="{ background: colorVariable(source.color) }"></i>
      <button type="button" class="source__open" @click="emit('edit', source)">
        <b>{{ source.name }}</b>
        <small v-if="source.problem" class="source__problem">{{ source.problem }}</small>
        <small>{{ syncedText(source) }}</small>
      </button>
      <SwitchToggle
        :checked="source.visible"
        :label="t('calendar.show', { name: source.name })"
        :disabled="saving === source.id"
        @toggle="toggle(source, $event)"
      />
    </div>
  </AppCard>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.source {
  display: flex;
  align-items: center;
  gap: $space-10;
}

.source__dot {
  flex-shrink: 0;
  width: $calendar-source-dot-size;
  height: $calendar-source-dot-size;
  border-radius: $radius-round;
}

.source__open {
  display: grid;
  flex: 1;
  min-width: 0;
  padding: 0;
  text-align: left;
  background: none;
  border: 0;

  b {
    overflow-wrap: anywhere;
    font-weight: $font-weight-semibold;
  }

  &:hover b {
    color: var(--color-primary-light);
  }
}

.source__problem {
  color: var(--color-warning);
}
</style>
