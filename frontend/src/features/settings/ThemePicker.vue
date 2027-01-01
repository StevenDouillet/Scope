<script setup lang="ts">
import { t } from '@/i18n';
import { customVariables, themeAttribute, THEMES, themeStyles, type Theme } from '@/theme';

/** Choix du thème : chaque carte est un aperçu, peint avec les couleurs de son thème et les retouches de l'utilisateur. */
const model = defineModel<Theme>({ required: true });
defineProps<{ disabled?: boolean }>();
</script>

<template>
  <div class="themes" role="radiogroup" :aria-label="t('settings.theme.title')">
    <label
      v-for="theme in THEMES"
      :key="theme"
      class="theme"
      :class="{ 'theme--on': theme === model, 'theme--disabled': disabled }"
    >
      <input
        v-model="model"
        class="visually-hidden"
        type="radio"
        name="theme"
        :value="theme"
        :disabled="disabled"
      />
      <span
        class="theme__preview"
        :data-theme="themeAttribute(theme)"
        :style="customVariables(theme, themeStyles[theme])"
        aria-hidden="true"
      >
        <span class="theme__menu"><i></i><i></i><i></i></span>
        <span class="theme__card"><b></b><i></i><em></em></span>
      </span>
      <span class="theme__name">{{ t(`settings.theme.${theme}`) }}</span>
      <small>{{ t(`settings.theme.${theme}_DETAIL`) }}</small>
    </label>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.themes {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: $space-12;
}

.theme {
  position: relative;
  display: grid;
  gap: $space-4;
  padding: $space-10;
  background: var(--input-background);
  border: $border-width solid var(--color-border-strong);
  border-radius: $radius-lg;
  cursor: pointer;

  &:hover {
    border-color: var(--color-primary);
  }

  &:has(:focus-visible) {
    outline: 2px solid var(--color-primary);
    outline-offset: 2px;
  }
}

.theme--on {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 1px var(--color-primary);
}

.theme--disabled:not(.theme--on) {
  opacity: 0.5;
  cursor: default;
}

.theme__name {
  margin-top: $space-6;
  font-weight: $font-weight-semibold;
}

// Page miniature : menu, carte, titre, texte et bouton.
.theme__preview {
  display: flex;
  gap: $space-10;
  height: 92px;
  overflow: hidden;
  background: var(--page-decoration) right bottom / 80px no-repeat var(--color-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-md;
}

.theme__menu {
  display: grid;
  align-content: start;
  gap: $space-6;
  width: 26%;
  padding: $space-10 $space-8;
  background: var(--sidebar-background);

  i {
    height: 6px;
    background: var(--color-border-stronger);
    border-radius: $radius-xs;

    &:first-child {
      background: var(--color-primary);
    }
  }
}

.theme__card {
  display: grid;
  flex: 1;
  align-content: start;
  gap: $space-8;
  margin: $space-10 $space-10 $space-10 0;
  padding: $space-10;
  background: var(--card-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  box-shadow: var(--card-shadow);

  b,
  i {
    width: 60%;
    height: 7px;
    background: var(--color-text-primary);
    border-radius: $radius-xs;
  }

  i {
    width: 85%;
    height: 5px;
    background: var(--chart-bar);
  }

  em {
    width: 40%;
    height: 14px;
    background: var(--color-primary);
    border-radius: $radius-sm;
  }
}
</style>
