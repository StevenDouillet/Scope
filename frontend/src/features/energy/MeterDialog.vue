<script setup lang="ts">
import { ref } from 'vue';
import FormModal from '@/components/form/FormModal.vue';
import TextField from '@/components/form/TextField.vue';
import { t } from '@/i18n';
import { energyApi, type EnergyMeter } from '@/services/api/energyApi';

/** Relie un compteur par son jeton, ou remplace le jeton d'un compteur déjà relié. */
const props = defineProps<{ meter: EnergyMeter | null }>();
const emit = defineEmits<{ saved: []; close: [] }>();

const STEPS = ['energy.guide.step1', 'energy.guide.step2', 'energy.guide.step3'] as const;

const token = ref<string | null>(null);
const save = () => energyApi.connect(token.value ?? '');
const remove = props.meter
  ? { confirm: t('energy.confirmRemove'), run: energyApi.disconnect }
  : undefined;
</script>

<template>
  <FormModal
    :title="meter ? t('energy.replaceToken') : t('energy.connect')"
    :save="save"
    :remove="remove"
    @saved="emit('saved')"
    @close="emit('close')"
  >
    <ol class="guide">
      <li v-for="step in STEPS" :key="step">{{ t(step) }}</li>
    </ol>
    <p class="guide__links">
      <a
        href="https://mon-compte-particulier.enedis.fr/enregistrement-collecte-donnees"
        target="_blank"
        rel="noopener noreferrer"
        >{{ t('energy.guide.enedisLink') }} ↗</a
      >
      <a href="https://conso.boris.sh" target="_blank" rel="noopener noreferrer"
        >{{ t('energy.guide.consoLink') }} ↗</a
      >
    </p>
    <TextField v-model="token" required :maxlength="4000" :label="t('energy.token')" />
    <small>{{ t('energy.guide.note') }}</small>
  </FormModal>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.guide {
  display: grid;
  gap: $space-8;
  margin: 0;
  padding-left: $space-18;
  color: var(--color-text-secondary);
}

.guide__links {
  display: flex;
  flex-wrap: wrap;
  gap: $space-6 $space-18;
  margin: 0;

  a {
    color: var(--color-primary-light);
  }
}
</style>
