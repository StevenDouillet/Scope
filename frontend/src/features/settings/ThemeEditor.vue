<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue';
import SegmentedControl from '@/components/ui/SegmentedControl.vue';
import { t } from '@/i18n';
import { ApiError } from '@/services/api/apiError';
import { useSessionStore } from '@/stores/session';
import { useToastStore } from '@/stores/toast';
import { originalColors, previewStyle, type Theme } from '@/theme';
import {
  COLOR_VARIABLES,
  CORNERS,
  emptyStyle,
  FONTS,
  MAIN_COLORS,
  TINT_COLORS,
  type Corners,
  type Font,
  type ThemeColor,
  type ThemeStyle,
} from '@/theme/style';

/**
 * Éditeur du thème affiché, pour l'utilisateur connecté seulement. Chaque retouche
 * s'essaie aussitôt sur toute l'application ; rien n'est gardé sans enregistrer.
 */
const props = defineProps<{ theme: Theme }>();
const emit = defineEmits<{ close: [] }>();

const session = useSessionStore();
const toast = useToastStore();

const saved = session.user?.themeStyles[props.theme] ?? emptyStyle();
const draft = ref<ThemeStyle>({ ...saved, colors: { ...saved.colors } });
const saving = ref(false);
const error = ref<string | null>(null);

const original = originalColors(props.theme);
/** Couleur affichée : celle choisie, sinon celle du thème (un thème sans pastels montre ses cartes). */
const colorOf = (name: ThemeColor): string =>
  draft.value.colors[name] ??
  original[COLOR_VARIABLES[name]] ??
  original[COLOR_VARIABLES.CARD] ??
  '#808080';

function setColor(name: ThemeColor, event: Event): void {
  draft.value.colors[name] = (event.target as HTMLInputElement).value;
}

function resetColor(name: ThemeColor): void {
  draft.value.colors = Object.fromEntries(
    Object.entries(draft.value.colors).filter(([key]) => key !== name),
  );
}

const fonts = (Object.keys(FONTS) as Font[]).map((id) => {
  const font = FONTS[id];
  return {
    id,
    label: 'name' in font ? font.name : t('settings.theme.editor.systemFont'),
    body: font.body,
  };
});

const cornerOptions = CORNERS.map((value) => ({
  value,
  label: t(`settings.theme.editor.corners.${value}`),
}));
const corners = computed<Corners>({
  get: () => draft.value.corners ?? (props.theme === 'GARDEN' ? 'ROUND' : 'SOFT'),
  set: (value) => {
    draft.value.corners = value;
  },
});

const isOriginal = computed(
  () =>
    Object.keys(draft.value.colors).length === 0 &&
    !draft.value.headingFont &&
    !draft.value.bodyFont &&
    !draft.value.corners,
);

watch(
  draft,
  (style) => {
    previewStyle(style);
  },
  { deep: true },
);
onBeforeUnmount(() => {
  previewStyle(null);
});

async function save(): Promise<void> {
  saving.value = true;
  error.value = null;
  try {
    await session.customizeTheme(props.theme, draft.value);
    toast.notify(t('settings.theme.editor.saved'));
    emit('close');
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : t('common.saveError');
  } finally {
    saving.value = false;
  }
}
</script>

<template>
  <form class="editor" @submit.prevent="save">
    <p class="editor__hint">{{ t('settings.theme.editor.hint') }}</p>

    <fieldset class="field-group">
      <legend>{{ t('settings.theme.editor.colors') }}</legend>
      <div class="editor__colors">
        <div v-for="name in MAIN_COLORS" :key="name" class="editor__color">
          <label>
            <input type="color" :value="colorOf(name)" @input="setColor(name, $event)" />
            {{ t(`settings.theme.editor.color.${name}`) }}
          </label>
          <button
            v-if="draft.colors[name]"
            type="button"
            class="editor__undo"
            :title="t('settings.theme.editor.resetColor')"
            :aria-label="`${t('settings.theme.editor.resetColor')} : ${t(`settings.theme.editor.color.${name}`)}`"
            @click="resetColor(name)"
          >
            ↺
          </button>
        </div>
      </div>
    </fieldset>

    <fieldset class="field-group">
      <legend>{{ t('settings.theme.editor.tints') }}</legend>
      <div class="editor__tints">
        <input
          v-for="(name, index) in TINT_COLORS"
          :key="name"
          type="color"
          :value="colorOf(name)"
          :aria-label="t('settings.theme.editor.tint', { number: index + 1 })"
          @input="setColor(name, $event)"
        />
      </div>
    </fieldset>

    <fieldset class="field-group">
      <legend>{{ t('settings.theme.editor.fonts') }}</legend>
      <div class="field-row">
        <label class="field">
          <span>{{ t('settings.theme.editor.headingFont') }}</span>
          <select v-model="draft.headingFont">
            <option :value="null">{{ t('settings.theme.editor.themeFont') }}</option>
            <option v-for="font in fonts" :key="font.id" :value="font.id">{{ font.label }}</option>
          </select>
        </label>
        <label class="field">
          <span>{{ t('settings.theme.editor.bodyFont') }}</span>
          <select v-model="draft.bodyFont">
            <option :value="null">{{ t('settings.theme.editor.themeFont') }}</option>
            <option v-for="font in fonts.filter((f) => f.body)" :key="font.id" :value="font.id">
              {{ font.label }}
            </option>
          </select>
        </label>
      </div>
    </fieldset>

    <fieldset class="field-group">
      <legend>{{ t('settings.theme.editor.cornersTitle') }}</legend>
      <SegmentedControl v-model="corners" :options="cornerOptions" />
    </fieldset>

    <p v-if="error" class="editor__error" role="alert">{{ error }}</p>

    <div class="editor__actions">
      <button type="button" :disabled="isOriginal" @click="draft = emptyStyle()">
        {{ t('settings.theme.editor.original') }}
      </button>
      <span class="editor__space"></span>
      <button type="button" @click="emit('close')">{{ t('common.cancel') }}</button>
      <button type="submit" class="primary" :disabled="saving">{{ t('common.save') }}</button>
    </div>
  </form>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.editor {
  display: grid;
  gap: $space-16;
  margin-top: $space-16;
}

.editor__hint {
  margin: 0;
  color: var(--color-text-muted);
  font-size: $font-size-12;
}

.editor__colors {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: $space-10 $space-12;
}

.editor__color {
  display: flex;
  align-items: center;
  min-height: 34px;

  label {
    display: flex;
    flex: 1;
    align-items: center;
    gap: $space-10;
    cursor: pointer;
  }
}

.editor__tints {
  display: flex;
  flex-wrap: wrap;
  gap: $space-12;
}

// Pastille de couleur : le sélecteur natif s'ouvre au clic.
input[type='color'] {
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  padding: 0;
  overflow: hidden;
  appearance: none;
  border: 2px solid var(--color-border-stronger);
  border-radius: $radius-round;
  cursor: pointer;

  &:hover {
    border-color: var(--color-primary);
  }

  &:focus-visible {
    outline: 2px solid var(--color-primary);
    outline-offset: 2px;
  }

  &::-webkit-color-swatch-wrapper {
    padding: 0;
  }

  // Règles séparées : un navigateur ignore tout le groupe s'il ne connaît pas l'un des deux.
  &::-webkit-color-swatch {
    border: 0;
    border-radius: $radius-round;
  }

  &::-moz-color-swatch {
    border: 0;
    border-radius: $radius-round;
  }
}

.editor__undo {
  padding: $space-4 $space-9;
  background: none;
  border-color: transparent;
  color: var(--color-text-muted);
}

.editor__error {
  margin: 0;
  color: var(--color-danger-text);
  font-size: $font-size-13;
}

.editor__actions {
  display: flex;
  flex-wrap: wrap;
  gap: $space-8;
}

.editor__space {
  flex: 1;

  // Mobile : Annuler et Enregistrer restent côte à côte, sous le retour à l'original.
  @include below($breakpoint-mobile) {
    flex-basis: 100%;
  }
}
</style>
