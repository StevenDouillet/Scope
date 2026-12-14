<script setup lang="ts">
import { ref } from 'vue';
import { useRoute } from 'vue-router';
import AppIcon from '@/components/ui/AppIcon.vue';
import { t } from '@/i18n';
import { authApi } from '@/services/api/authApi';
import AuthLayout from './AuthLayout.vue';
import { authErrorMessage, isPlausibleEmail } from './authErrors';

const route = useRoute();
const email = ref(typeof route.query.email === 'string' ? route.query.email : '');
const submitting = ref(false);
const formError = ref<string | null>(null);
/** Adresse saisie une fois la demande envoyée ; la réponse ne dit pas si elle a un compte. */
const sentTo = ref<string | null>(null);

async function submit(): Promise<void> {
  formError.value = null;
  if (!isPlausibleEmail(email.value)) {
    formError.value = t('auth.errors.invalidEmail');
    return;
  }
  submitting.value = true;
  try {
    await authApi.forgotPassword(email.value.trim());
    sentTo.value = email.value.trim();
  } catch (e) {
    formError.value = authErrorMessage(e);
  } finally {
    submitting.value = false;
  }
}
</script>

<template>
  <AuthLayout
    v-if="sentTo"
    icon="mailCheck"
    :title="t('auth.forgot.sentTitle')"
    :tagline="t('auth.forgot.sentText', { email: sentTo })"
  >
    <template #footer>
      <RouterLink class="auth__link" :to="{ name: 'login', query: { email: sentTo } }">
        {{ t('auth.back') }}
      </RouterLink>
    </template>
  </AuthLayout>

  <AuthLayout v-else :title="t('auth.forgot.title')" :tagline="t('auth.forgot.tagline')">
    <form class="auth__form" novalidate @submit.prevent="submit">
      <label class="auth__field">
        <AppIcon name="mail" class="auth__field-icon" />
        <input
          v-model="email"
          type="email"
          autocomplete="email"
          :placeholder="t('auth.email.address')"
          :aria-label="t('auth.email.address')"
        />
      </label>
      <p v-if="formError" class="auth__error" role="alert">{{ formError }}</p>
      <button type="submit" class="auth__submit" :disabled="submitting">
        {{ t('auth.forgot.submit') }}
      </button>
    </form>
    <template #footer>
      <RouterLink class="auth__link" :to="{ name: 'login' }">{{ t('auth.back') }}</RouterLink>
    </template>
  </AuthLayout>
</template>

<style scoped lang="scss">
@use './auth';
</style>
