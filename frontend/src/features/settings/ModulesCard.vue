<script setup lang="ts">
import { ref } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import AppIcon from '@/components/ui/AppIcon.vue';
import AppModal from '@/components/ui/AppModal.vue';
import SwitchToggle from '@/components/ui/SwitchToggle.vue';
import { MODULES, type ModuleDescriptor } from '@/features/modules/moduleRegistry';
import { t } from '@/i18n';
import { useCountersStore } from '@/stores/counters';
import { useModulesStore } from '@/stores/modules';
import { useToastStore } from '@/stores/toast';

/** Modules affichés dans l'application. Chaque changement est enregistré aussitôt. */

const modules = useModulesStore();
const counters = useCountersStore();
const toast = useToastStore();

/** Module dont la désactivation attend une confirmation. */
const confirming = ref<ModuleDescriptor | null>(null);
const saving = ref(false);

async function setEnabled(module: ModuleDescriptor, enabled: boolean): Promise<void> {
  confirming.value = null;
  saving.value = true;
  const name = t(module.label);
  try {
    await modules.setEnabled(module.id, enabled);
    toast.notify(t(enabled ? 'modules.enabled' : 'modules.disabled', { name }));
    if (enabled) void counters.refresh();
  } catch {
    toast.notify(t('common.saveError'));
  } finally {
    saving.value = false;
  }
}

function onToggle(module: ModuleDescriptor, enabled: boolean): void {
  if (enabled) void setEnabled(module, true);
  else confirming.value = module;
}
</script>

<template>
  <AppCard :title="t('modules.title')" :subtitle="t('modules.subtitle')">
    <ul class="modules">
      <li v-for="module in MODULES" :key="module.id" class="line modules__item">
        <span class="modules__icon" :class="{ 'modules__icon--on': modules.isEnabled(module.id) }">
          <AppIcon :name="module.icon" />
        </span>
        <span class="modules__text">
          <b>{{ t(module.label) }}</b>
          <small>{{ t(module.description) }}</small>
        </span>
        <SwitchToggle
          :checked="modules.isEnabled(module.id)"
          :label="t(module.label)"
          :disabled="saving"
          @toggle="onToggle(module, $event)"
        />
      </li>
    </ul>
  </AppCard>

  <AppModal
    v-if="confirming"
    :title="t('modules.confirmTitle', { name: t(confirming.label) })"
    @close="confirming = null"
  >
    <p>{{ t('modules.confirmText') }}</p>
    <div class="modules__actions">
      <button type="button" @click="confirming = null">{{ t('common.cancel') }}</button>
      <button type="button" class="primary" @click="setEnabled(confirming, false)">
        {{ t('modules.disable') }}
      </button>
    </div>
  </AppModal>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.modules {
  margin: 0;
  padding: 0;
  list-style: none;
}

.modules__item {
  @include tint-cycle;

  gap: $space-14;
}

.modules__icon {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: $radius-md;
  background: var(--input-background);
  color: var(--color-text-muted);
}

.modules__icon--on {
  background: var(--tint, var(--color-primary-subtle));
  color: var(--tint-ink, var(--color-primary-light));
}

.modules__text {
  flex: 1;
  min-width: 0;

  small {
    display: block;
    margin-top: $space-2;
  }
}

.modules__actions {
  display: flex;
  justify-content: flex-end;
  gap: $space-8;
}
</style>
