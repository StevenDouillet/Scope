<script setup lang="ts">
import { computed } from 'vue';
import { isoTime } from '@/utils/date';
import { useWeather } from './useWeather';

const { status, rain } = useWeather();

/** Bandeau sous la carte : chargement, erreur, ou alerte pluie des 12 prochaines heures. */
const notice = computed((): { tag: string; level: 'ok' | 'warn' | ''; text: string } => {
  switch (status.value) {
    case 'loading':
      return { tag: 'Chargement', level: '', text: 'Récupération de la météo…' };
    case 'no-location':
      return {
        tag: 'Localisation',
        level: 'warn',
        text: 'Impossible de déterminer ta position (appareil et adresse IP). Vérifie ta connexion puis rouvre un onglet.',
      };
    case 'error':
      return {
        tag: 'Hors ligne',
        level: 'warn',
        text: 'Service météo injoignable. Nouvel essai au prochain onglet.',
      };
    default:
      return rain.value
        ? {
            tag: 'Pluie',
            level: 'warn',
            text: `Risque élevé vers ${isoTime(rain.value.time)} (${String(rain.value.precipitationProbability)}%). Pense au parapluie.`,
          }
        : {
            tag: 'Sec',
            level: 'ok',
            text: 'Pas de pluie significative dans les 12 prochaines heures.',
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
