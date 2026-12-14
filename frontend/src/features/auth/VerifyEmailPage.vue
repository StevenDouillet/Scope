<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import AppIcon from '@/components/ui/AppIcon.vue';
import { t } from '@/i18n';
import { authApi } from '@/services/api/authApi';
import { useSessionStore } from '@/stores/session';
import AuthLayout from './AuthLayout.vue';
import { authErrorMessage, isPlausibleEmail, problemCode } from './authErrors';

const route = useRoute();
const router = useRouter();
const session = useSessionStore();

/** Jeton du lien reçu par e-mail (`#/verify-email?token=…`). */
const token = typeof route.query.token === 'string' ? route.query.token : '';
const state = ref<'checking' | 'failed'>(token ? 'checking' : 'failed');
const failure = ref(t('auth.verify.failedText'));
const email = ref('');
const formError = ref<string | null>(null);
const resent = ref(false);

onMounted(async () => {
  if (!token) return;
  try {
    // Le lien confirme l'adresse et ouvre directement la session.
    await session.startSession(await authApi.verifyEmail(token));
    await router.replace('/');
  } catch (e) {
    // Lien invalide : texte dédié ; autre panne (réseau…) : message de l'erreur.
    if (problemCode(e) !== 'invalid-link') failure.value = authErrorMessage(e);
    state.value = 'failed';
  }
});

async function resend(): Promise<void> {
  formError.value = null;
  if (!isPlausibleEmail(email.value)) {
    formError.value = t('auth.errors.invalidEmail');
    return;
  }
  try {
    await authApi.resendVerification(email.value.trim());
    resent.value = true;
  } catch (e) {
    formError.value = authErrorMessage(e);
  }
}
</script>

<template>
  <AuthLayout v-if="state === 'checking'" icon="mailCheck" :title="t('auth.verify.title')">
    <p class="muted" role="status">{{ t('auth.verify.pending') }}</p>
  </AuthLayout>

  <AuthLayout v-else icon="circleAlert" :title="t('auth.verify.failedTitle')" :tagline="failure">
    <p v-if="resent" class="auth__notice" role="status">{{ t('auth.verify.resent') }}</p>
    <form v-else class="auth__form" novalidate @submit.prevent="resend">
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
      <button type="submit" class="auth__submit">{{ t('auth.verify.resend') }}</button>
    </form>
    <template #footer>
      <RouterLink class="auth__link" :to="{ name: 'login' }">{{ t('auth.back') }}</RouterLink>
    </template>
  </AuthLayout>
</template>

<style scoped lang="scss">
@use './auth';
</style>
