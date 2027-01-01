<script setup lang="ts">
import { reactive } from 'vue';
import { tagHue } from '@/features/workitems/tags';
import { platform } from '@/platform/platformAdapter';
import type { Shortcut } from '@/services/api/shortcutsApi';
import { t } from '@/i18n';
import { hostOf } from '@/utils/url';

defineProps<{ shortcuts: readonly Shortcut[] }>();

/** Icônes qui n'ont pas pu être chargées → initiale à la place. */
const failed = reactive<Record<string, boolean>>({});

const titleOf = (shortcut: Shortcut): string => `${shortcut.name} · ${hostOf(shortcut.url)}`;
</script>

<template>
  <nav v-if="shortcuts.length" class="strip" :aria-label="t('nav.shortcuts')">
    <a
      v-for="shortcut in shortcuts"
      :key="shortcut.id"
      :href="shortcut.url"
      class="strip__link"
      :style="{ '--hue': tagHue(hostOf(shortcut.url)) }"
      :title="titleOf(shortcut)"
    >
      <span class="strip__icon">
        <template v-if="failed[shortcut.id]">{{ shortcut.name.charAt(0).toUpperCase() }}</template>
        <img
          v-else
          :src="platform().faviconUrl(shortcut.url)"
          alt=""
          @error="failed[shortcut.id] = true"
        />
      </span>
      {{ shortcut.name }}
    </a>
    <RouterLink
      class="strip__link strip__manage"
      to="/shortcuts"
      :title="t('dashboard.manageShortcuts')"
      >＋</RouterLink
    >
  </nav>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.strip {
  display: flex;
  flex-wrap: wrap;
  gap: $space-8;
  margin-bottom: $space-18;
}

// Couleurs dérivées de la teinte de l'hôte, comme les étiquettes.
.strip__link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 5px $space-11 5px $space-6;
  border-radius: $radius-sm;
  font-size: $font-size-13;
  font-weight: $font-weight-semibold;
  text-decoration: none;
  background: hsl(var(--hue) var(--link-tint));
  border: $border-width solid hsl(var(--hue) var(--link-tint-border));
  color: hsl(var(--hue) var(--link-tint-text));
  transition:
    border-color 0.15s,
    transform 0.15s;

  &:hover {
    border-color: hsl(var(--hue) var(--link-tint-hover));
    transform: translateY(-1px);
  }
}

.strip__icon {
  display: grid;
  place-items: center;
  width: 20px;
  height: 20px;
  border-radius: $radius-xs;
  background: hsl(var(--hue) var(--link-tint-icon));
  font-size: $font-size-11;
  font-weight: $font-weight-heavy;

  img {
    width: 14px;
    height: 14px;
  }
}

.strip__manage {
  padding: 5px $space-10;
  background: none;
  border: $border-width dashed var(--color-border-stronger);
  color: var(--color-text-muted);

  &:hover {
    color: var(--color-primary-light);
    border-color: var(--color-primary);
  }
}
</style>
