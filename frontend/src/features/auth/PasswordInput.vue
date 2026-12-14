<script setup lang="ts">
import { ref } from 'vue';
import AppIcon from '@/components/ui/AppIcon.vue';
import { t } from '@/i18n';

/** Champ de mot de passe avec cadenas et bouton pour afficher ou masquer la saisie. */
const props = defineProps<{
  label: string;
  /** `current-password` à la connexion, `new-password` à la création. */
  autocomplete: 'current-password' | 'new-password';
}>();
const model = defineModel<string>({ required: true });
const visible = ref(false);
</script>

<template>
  <label class="auth__field">
    <AppIcon name="lock" class="auth__field-icon" />
    <input
      v-model="model"
      :type="visible ? 'text' : 'password'"
      :autocomplete="props.autocomplete"
      :placeholder="props.label"
      :aria-label="props.label"
    />
    <button
      type="button"
      class="password__reveal"
      :aria-label="visible ? t('auth.email.hidePassword') : t('auth.email.showPassword')"
      :aria-pressed="visible"
      @click="visible = !visible"
    >
      <AppIcon :name="visible ? 'eyeOff' : 'eye'" />
    </button>
  </label>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;
@use './auth';

.password__reveal {
  position: absolute;
  right: $space-6;
  display: grid;
  place-items: center;
  padding: $space-6;
  background: none;
  border-color: transparent;
  color: var(--color-text-muted);

  &:hover {
    color: var(--color-text-primary);
    border-color: transparent;
  }
}
</style>
