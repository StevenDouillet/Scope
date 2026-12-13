<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import AppCard from '@/components/ui/AppCard.vue';
import AppIcon from '@/components/ui/AppIcon.vue';
import SegmentedControl from '@/components/ui/SegmentedControl.vue';
import { locale, t, type Locale } from '@/i18n';
import { ApiError } from '@/services/api/apiError';
import { useSessionStore } from '@/stores/session';
import { useToastStore } from '@/stores/toast';

/** Longueur maximale du nom affiché (contrainte du backend). */
const DISPLAY_NAME_MAX_LENGTH = 100;

/** Chaque langue est écrite dans sa propre langue, comme dans la plupart des applications. */
const LANGUAGES: readonly { value: Locale; label: string }[] = [
  { value: 'fr', label: 'Français' },
  { value: 'en', label: 'English' },
];

const session = useSessionStore();
const toast = useToastStore();

const displayName = ref(session.displayName ?? '');
const language = ref<Locale>(session.user?.language ?? locale.value);
const saving = ref(false);
const error = ref<string | null>(null);

// Le profil peut arriver après l'ouverture de la page (restauration de session).
watch(
  () => session.user,
  (user) => {
    if (!user) return;
    displayName.value = user.displayName ?? '';
    language.value = user.language;
  },
);

const dirty = computed(
  () =>
    displayName.value.trim() !== (session.displayName ?? '') ||
    language.value !== (session.user?.language ?? locale.value),
);

async function save(): Promise<void> {
  if (saving.value) return;
  saving.value = true;
  error.value = null;
  try {
    await session.updateSettings({
      displayName: displayName.value.trim(),
      language: language.value,
    });
    toast.notify(t('settings.saved'));
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : t('common.saveError');
  } finally {
    saving.value = false;
  }
}
</script>

<template>
  <PageHeader :title="t('nav.settings')" :description="t('settings.description')" />

  <form class="settings" autocomplete="off" @submit.prevent="save">
    <AppCard :title="t('settings.profile.title')" :subtitle="session.user?.email">
      <label class="settings__field">
        <span class="settings__label"
          ><AppIcon name="user" :size="16" />{{ t('settings.profile.name') }}</span
        >
        <input
          v-model="displayName"
          :placeholder="t('settings.profile.placeholder')"
          :maxlength="DISPLAY_NAME_MAX_LENGTH"
        />
      </label>
    </AppCard>

    <AppCard :title="t('settings.language.title')" :subtitle="t('settings.language.subtitle')">
      <div class="settings__language">
        <SegmentedControl v-model="language" :options="LANGUAGES" />
      </div>
    </AppCard>

    <p v-if="error" class="settings__error" role="alert">{{ error }}</p>
    <div class="settings__actions">
      <button type="submit" class="primary" :disabled="!dirty || saving">
        {{ saving ? t('settings.saving') : t('common.save') }}
      </button>
    </div>
  </form>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.settings {
  display: grid;
  gap: $space-16;
  max-width: 640px;
  margin-top: $space-16;
}

.settings__field {
  display: grid;
  gap: $space-8;
}

.settings__label {
  display: flex;
  align-items: center;
  gap: $space-8;
  color: var(--color-text-secondary);
  font-size: $font-size-13;
}

.settings__language {
  display: flex;
  align-items: center;
  gap: $space-12;
  color: var(--color-text-secondary);
}

.settings__error {
  margin: 0;
  color: var(--color-danger-text);
  font-size: $font-size-13;
}

.settings__actions {
  display: flex;
  justify-content: flex-end;

  button:disabled {
    cursor: not-allowed;
    opacity: 0.5;
    filter: none;
  }
}
</style>
