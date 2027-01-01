<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import AppCard from '@/components/ui/AppCard.vue';
import AppIcon from '@/components/ui/AppIcon.vue';
import SegmentedControl from '@/components/ui/SegmentedControl.vue';
import { locale, t, type Locale } from '@/i18n';
import { ApiError } from '@/services/api/apiError';
import { useSessionStore } from '@/stores/session';
import { useToastStore } from '@/stores/toast';
import { theme, type Theme } from '@/theme';
import ModulesCard from './ModulesCard.vue';
import ThemeEditor from './ThemeEditor.vue';
import ThemePicker from './ThemePicker.vue';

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
const chosenTheme = ref<Theme>(session.user?.theme ?? theme.value);
/** Éditeur de thème ouvert : le choix du thème est bloqué le temps des retouches. */
const editingTheme = ref(false);
const saving = ref(false);
const error = ref<string | null>(null);

/** Pause de frappe après laquelle le nom est enregistré. */
const TYPING_PAUSE_MS = 800;
let typing: ReturnType<typeof setTimeout> | undefined;

// Le profil peut arriver après l'ouverture de la page (restauration de session). Ensuite, la
// saisie fait foi : la réponse d'un enregistrement ne doit pas effacer des lettres tapées depuis.
watch(
  () => session.user?.id,
  () => {
    displayName.value = session.displayName ?? '';
    language.value = session.user?.language ?? locale.value;
    chosenTheme.value = session.user?.theme ?? theme.value;
  },
);

const isDirty = (): boolean =>
  displayName.value.trim() !== (session.displayName ?? '') ||
  language.value !== (session.user?.language ?? locale.value) ||
  chosenTheme.value !== (session.user?.theme ?? theme.value);

/**
 * Enregistre les réglages s'ils ont changé. Un changement fait pendant un enregistrement est
 * envoyé juste après, pour que la dernière valeur l'emporte toujours.
 */
async function save(): Promise<void> {
  clearTimeout(typing);
  if (saving.value || !session.user || !isDirty()) return;
  saving.value = true;
  error.value = null;
  const sent = {
    displayName: displayName.value.trim(),
    language: language.value,
    theme: chosenTheme.value,
  };
  try {
    await session.updateSettings(sent);
    toast.notify(t('settings.saved'));
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : t('common.saveError');
    // La langue et le thème affichés restent ceux du compte ; le nom saisi est gardé pour réessayer.
    language.value = session.user.language;
    chosenTheme.value = session.user.theme;
    return;
  } finally {
    saving.value = false;
  }
  if (
    displayName.value.trim() !== sent.displayName ||
    language.value !== sent.language ||
    chosenTheme.value !== sent.theme
  ) {
    await save();
  }
}

function saveAfterPause(): void {
  clearTimeout(typing);
  typing = setTimeout(() => void save(), TYPING_PAUSE_MS);
}

watch([language, chosenTheme], () => void save());
onBeforeUnmount(() => void save());
</script>

<template>
  <PageHeader :title="t('nav.settings')" :description="t('settings.description')" />

  <div class="settings">
    <div class="settings__column">
      <AppCard :title="t('settings.profile.title')" :subtitle="session.user?.email">
        <label class="settings__field">
          <span class="settings__label"
            ><AppIcon name="user" :size="16" />{{ t('settings.profile.name') }}</span
          >
          <input
            v-model="displayName"
            autocomplete="off"
            :placeholder="t('settings.profile.placeholder')"
            :maxlength="DISPLAY_NAME_MAX_LENGTH"
            @input="saveAfterPause"
            @change="save"
          />
        </label>
      </AppCard>

      <AppCard :title="t('settings.theme.title')" :subtitle="t('settings.theme.subtitle')">
        <template v-if="session.user && !editingTheme" #actions>
          <button type="button" @click="editingTheme = true">
            {{ t('settings.theme.customize') }}
          </button>
        </template>
        <ThemePicker v-model="chosenTheme" :disabled="editingTheme" />
        <ThemeEditor v-if="editingTheme" :theme="chosenTheme" @close="editingTheme = false" />
      </AppCard>

      <AppCard :title="t('settings.language.title')" :subtitle="t('settings.language.subtitle')">
        <div class="settings__language">
          <SegmentedControl v-model="language" :options="LANGUAGES" />
        </div>
      </AppCard>

      <p v-if="error" class="settings__error" role="alert">{{ error }}</p>
    </div>

    <ModulesCard />
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.settings {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  align-items: start;
  gap: $space-16;
  margin-top: $space-16;

  // Écran étroit : les modules passent sous le profil et la langue.
  @include below($breakpoint-tablet) {
    grid-template-columns: minmax(0, 1fr);
  }
}

.settings__column {
  display: grid;
  gap: $space-16;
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
</style>
