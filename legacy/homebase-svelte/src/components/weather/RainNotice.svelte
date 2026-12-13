<script lang="ts">
  import { weatherStore } from '../../lib/stores/weather.svelte';
  import { isoTime } from '../../lib/utils/date';

  const notice = $derived.by((): { tag: string; level: 'ok' | 'warn' | ''; text: string } => {
    switch (weatherStore.status) {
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
      default: {
        const rain = weatherStore.rain;
        return rain
          ? {
              tag: 'Pluie',
              level: 'warn',
              text: `Risque élevé vers ${isoTime(rain.time)} (${rain.precipitationProbability}%). Pense au parapluie.`,
            }
          : {
              tag: 'Sec',
              level: 'ok',
              text: 'Pas de pluie significative dans les 12 prochaines heures.',
            };
      }
    }
  });
</script>

<div class="notice">
  <span class="tag {notice.level}">{notice.tag}</span>
  <span class="muted">{notice.text}</span>
</div>

<style>
  .notice {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 14px;
    padding-top: 14px;
    border-top: 1px solid var(--line);
  }
  .tag {
    margin: 0;
  }
</style>
