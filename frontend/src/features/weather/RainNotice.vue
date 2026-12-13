<script setup lang="ts">
import { computed } from 'vue';
import { t } from '@/i18n';
import { isoTime } from '@/utils/date';
import { useWeather } from './useWeather';

const { status, rain } = useWeather();

/** Bandeau sous la carte : chargement, erreur, ou alerte pluie des 12 prochaines heures. */
const notice = computed((): { tag: string; level: 'ok' | 'warn' | ''; text: string } => {
  switch (status.value) {
    case 'loading':
      return { tag: t('weather.notice.loadingTag'), level: '', text: t('weather.notice.loading') };
    case 'no-location':
      return {
        tag: t('weather.notice.noLocationTag'),
        level: 'warn',
        text: t('weather.notice.noLocation'),
      };
    case 'error':
      return {
        tag: t('weather.notice.offlineTag'),
        level: 'warn',
        text: t('weather.notice.offline'),
      };
    default:
      return rain.value
        ? {
            tag: t('weather.notice.rainTag'),
            level: 'warn',
            text: t('weather.notice.rain', {
              time: isoTime(rain.value.time),
              probability: rain.value.precipitationProbability,
            }),
          }
        : {
            tag: t('weather.notice.dryTag'),
            level: 'ok',
            text: t('weather.notice.dry'),
          };
  }
});
</script>

<template>
  <div class="notice">
    <span class="tag notice__tag" :class="notice.level">{{ notice.tag }}</span>
    <span class="muted">{{ notice.text }}</span>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.notice {
  display: flex;
  align-items: center;
  gap: $space-10;
  margin-top: $space-14;
  padding-top: $space-14;
  border-top: $border-width solid var(--color-border);
}

.notice__tag {
  margin: 0;
}
</style>
