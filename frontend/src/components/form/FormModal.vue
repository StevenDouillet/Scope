<script setup lang="ts">
import { ref } from 'vue';
import AppModal from '@/components/ui/AppModal.vue';
import { t } from '@/i18n';
import { ApiError } from '@/services/api/apiError';

/**
 * Fenêtre de saisie qui enregistre elle-même : elle reste ouverte, avec le message
 * d'erreur, si l'enregistrement échoue, pour ne jamais perdre une longue saisie.
 */
const props = defineProps<{
  title: string;
  /** Enregistre la saisie ; lève l'erreur de l'API en cas d'échec. */
  save: () => Promise<unknown>;
  /** Suppression proposée en bas à gauche, après confirmation. */
  remove?: { confirm: string; run: () => Promise<unknown> };
  wide?: boolean;
}>();

const emit = defineEmits<{
  /** Enregistré ou supprimé : la fenêtre peut se fermer et la page se recharger. */
  saved: [];
  close: [];
}>();

defineSlots<{ default: () => unknown }>();

const saving = ref(false);
const error = ref<string | null>(null);

async function run(action: () => Promise<unknown>): Promise<void> {
  if (saving.value) return;
  saving.value = true;
  error.value = null;
  try {
    await action();
    emit('saved');
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : t('common.saveError');
  } finally {
    saving.value = false;
  }
}

function onRemove(): void {
  if (props.remove && window.confirm(props.remove.confirm)) void run(props.remove.run);
}
</script>

<template>
  <AppModal :title="title" :wide="wide" @close="emit('close')">
    <form class="form" autocomplete="off" @submit.prevent="run(save)">
      <slot />
      <div class="form__footer">
        <p v-if="error" class="form__error" role="alert">{{ error }}</p>
        <div class="form__actions">
          <button
            v-if="remove"
            type="button"
            class="form__remove"
            :disabled="saving"
            @click="onRemove"
          >
            {{ t('common.delete') }}
          </button>
          <button type="button" @click="emit('close')">{{ t('common.cancel') }}</button>
          <button type="submit" class="primary" :disabled="saving">
            {{ saving ? t('common.saving') : t('common.save') }}
          </button>
        </div>
      </div>
    </form>
  </AppModal>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.form {
  display: flex;
  flex-direction: column;
  gap: $space-14;
}

// Toujours à portée : une longue fiche s'enregistre sans tout faire défiler.
.form__footer {
  position: sticky;
  bottom: -22px; // marge intérieure de la fenêtre
  margin: 0 (-$space-4) (-22px);
  padding: $space-12 $space-4 22px;
  background: var(--card-background);
  border-top: $border-width solid var(--color-border);

  @include below($breakpoint-mobile) {
    bottom: calc(-1 * (#{$space-18} + #{$safe-area-bottom}));
    margin-bottom: calc(-1 * (#{$space-18} + #{$safe-area-bottom}));
    padding-bottom: calc(#{$space-18} + #{$safe-area-bottom});
  }
}

.form__error {
  margin: 0 0 $space-10;
  color: var(--color-danger-text);
  font-size: $font-size-13;
}

.form__actions {
  display: flex;
  justify-content: flex-end;
  gap: $space-8;

  button:disabled {
    cursor: progress;
    opacity: 0.6;
  }
}

.form__remove {
  margin-right: auto;
  color: var(--color-danger-text);

  &:hover {
    border-color: var(--color-danger);
  }
}
</style>
