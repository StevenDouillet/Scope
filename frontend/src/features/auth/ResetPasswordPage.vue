<script setup lang="ts">
import { ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { t } from '@/i18n';
import { authApi } from '@/services/api/authApi';
import { useSessionStore } from '@/stores/session';
import AuthLayout from './AuthLayout.vue';
import { authErrorMessage, problemCode } from './authErrors';
import PasswordInput from './PasswordInput.vue';

/** Longueur minimale vérifiée avant envoi ; le serveur applique la même règle. */
const MIN_PASSWORD_LENGTH = 10;

const route = useRoute();
const router = useRouter();
const session = useSessionStore();

/** Jeton du lien reçu par e-mail (`#/reset-password?token=…`). */
const token = typeof route.query.token === 'string' ? route.query.token : '';
const password = ref('');
const submitting = ref(false);
const formError = ref<string | null>(null);
/** Lien absent, expiré ou déjà utilisé : il faut en demander un nouveau. */
const linkInvalid = ref(token === '');

async function submit(): Promise<void> {
  formError.value = null;
  if (password.value.trim().length < MIN_PASSWORD_LENGTH) {
    formError.value = t('auth.errors.weakPassword');
    return;
  }
  submitting.value = true;
  try {
    await session.startSession(await authApi.resetPassword(token, password.value));
    await router.replace('/');
  } catch (e) {
    if (problemCode(e) === 'invalid-link') linkInvalid.value = true;
    else formError.value = authErrorMessage(e);
  } finally {
    submitting.value = false;
  }
}
</script>

<template>
  <AuthLayout
    v-if="linkInvalid"
    icon="circleAlert"
    :title="t('auth.verify.failedTitle')"
    :tagline="t('auth.errors.invalidLink')"
  >
    <RouterLink class="auth__submit" :to="{ name: 'forgot-password' }">{{
      t('auth.newLink')
    }}</RouterLink>
    <template #footer>
      <RouterLink class="auth__link" :to="{ name: 'login' }">{{ t('auth.back') }}</RouterLink>
    </template>
  </AuthLayout>

  <AuthLayout v-else :title="t('auth.reset.title')" :tagline="t('auth.reset.tagline')">
    <form class="auth__form" novalidate @submit.prevent="submit">
      <PasswordInput
        v-model="password"
        :label="t('auth.reset.password')"
        autocomplete="new-password"
      />
      <p class="auth__hint">{{ t('auth.register.passwordHint') }}</p>
      <p v-if="formError" class="auth__error" role="alert">{{ formError }}</p>
      <button type="submit" class="auth__submit" :disabled="submitting">
        {{ t('auth.reset.submit') }}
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
