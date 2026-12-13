<script setup lang="ts" generic="S extends string">
import AppModal from '@/components/ui/AppModal.vue';
import { t } from '@/i18n';

/**
 * Coque commune des fenêtres d'édition (tâche, projet, candidature) :
 * titre de la fenêtre, statut, deadline et boutons. Les champs propres à
 * chaque type sont injectés par les emplacements `fields` (avant) et `extra` (après).
 */
defineProps<{
  title: string;
  statuses: readonly { value: S; label: string }[];
}>();

const status = defineModel<S>('status', { required: true });
/** Échéance `AAAA-MM-JJ` ; chaîne vide = pas d'échéance (valeur du champ date natif). */
const deadline = defineModel<string>('deadline', { required: true });

const emit = defineEmits<{
  save: [];
  close: [];
}>();

defineSlots<{
  fields: () => unknown;
  extra?: () => unknown;
}>();
</script>

<template>
  <AppModal :title="title" @close="emit('close')">
    <form class="edit-form" autocomplete="off" @submit.prevent="emit('save')">
      <slot name="fields" />

      <div class="edit-form__row">
        <label>
          <span>{{ t('common.status') }}</span>
          <select v-model="status">
            <option v-for="option in statuses" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
        </label>
        <label>
          <span>⏰ {{ t('common.deadline') }}</span>
          <div class="edit-form__date">
            <input v-model="deadline" type="date" />
            <button
              v-if="deadline"
              type="button"
              class="edit-form__clear"
              :title="t('common.removeDeadline')"
              @click="deadline = ''"
            >
              ✕
            </button>
          </div>
        </label>
      </div>

      <slot name="extra" />

      <div class="edit-form__actions">
        <button type="button" @click="emit('close')">{{ t('common.cancel') }}</button>
        <button type="submit" class="primary">{{ t('common.save') }}</button>
      </div>
    </form>
  </AppModal>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.edit-form {
  display: flex;
  flex-direction: column;
  gap: $space-14;

  // Les libellés des champs injectés suivent la même mise en forme.
  :deep(label) {
    display: flex;
    flex-direction: column;
    gap: $space-6;
    min-width: 0;
  }

  :deep(label > span) {
    font-size: $font-size-12;
    color: var(--color-text-secondary);
  }

  // Case à cocher sur une ligne (« Prioritaire »).
  :deep(label.check-row) {
    flex-direction: row;
    align-items: center;
    gap: $space-10;
  }

  :deep(label.check-row > span) {
    font-size: $font-size-14;
    color: var(--color-text-primary);
  }
}

.edit-form__row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: $space-12;
}

.edit-form__date {
  display: flex;
  gap: $space-6;

  input {
    flex: 1;
    min-width: 0;
  }
}

.edit-form__clear {
  padding: $space-4 $space-10;
  font-size: $font-size-12;
}

.edit-form__actions {
  display: flex;
  justify-content: flex-end;
  gap: $space-8;
  margin-top: $space-4;
}
</style>
