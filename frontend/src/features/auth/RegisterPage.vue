<script setup lang="ts">
import { ref } from 'vue';
import AppIcon from '@/components/ui/AppIcon.vue';
import { locale, t } from '@/i18n';
import { authApi } from '@/services/api/authApi';
import { useSessionStore } from '@/stores/session';
import AuthLayout from './AuthLayout.vue';
import { authErrorMessage, isPlausibleEmail } from './authErrors';
import GoogleMark from './GoogleMark.vue';
import PasswordInput from './PasswordInput.vue';

/** Longueur minimale vérifiée avant envoi ; le serveur applique la même règle. */
const MIN_PASSWORD_LENGTH = 10;

const session = useSessionStore();
const email = ref('');
const password = ref('');
const submitting = ref(false);
const formError = ref<string | null>(null);
/** Adresse à qui le lien de confirmation a été envoyé ; `null` tant que le formulaire est affiché. */
const sentTo = ref<string | null>(null);
const resent = ref(false);

async function submit(): Promise<void> {
  formError.value = null;
  if (!isPlausibleEmail(email.value)) {
    formError.value = t('auth.errors.invalidEmail');
    return;
  }
  if (password.value.trim().length < MIN_PASSWORD_LENGTH) {
    formError.value = t('auth.errors.weakPassword');
    return;
  }
  submitting.value = true;
  try {
    await authApi.register(email.value.trim(), password.value, locale.value);
    sentTo.value = email.value.trim();
    password.value = '';
  } catch (e) {
    formError.value = authErrorMessage(e);
  } finally {
    submitting.value = false;
  }
}

async function resend(): Promise<void> {
  if (!sentTo.value) return;
  try {
    await authApi.resendVerification(sentTo.value);
    resent.value = true;
  } catch (e) {
    formError.value = authErrorMessage(e);
  }
}
</script>

<template>
  <AuthLayout
    v-if="sentTo"
    icon="mailCheck"
    :title="t('auth.register.sentTitle')"
    :tagline="t('auth.register.sentText', { email: sentTo })"
  >
    <div class="auth__stack">
      <button v-if="!resent" type="button" class="auth__secondary" @click="resend">
        {{ t('auth.verify.resend') }}
      </button>
      <p v-else class="auth__notice" role="status">{{ t('auth.verify.resent') }}</p>
      <p v-if="formError" class="auth__error" role="alert">{{ formError }}</p>
    </div>
    <template #footer>
      <RouterLink class="auth__link" :to="{ name: 'login', query: { email: sentTo } }">
        {{ t('auth.back') }}
      </RouterLink>
    </template>
  </AuthLayout>

  <AuthLayout v-else :title="t('auth.register.title')" :tagline="t('auth.register.tagline')">
    <button
      type="button"
      class="auth__google"
      :disabled="!session.isGoogleConfigured"
      @click="session.signInWithGoogle()"
    >
      <GoogleMark />{{ t('auth.register.google') }}
    </button>

    <div class="auth__divider">
      <span>{{ t('auth.or') }}</span>
    </div>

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
      <PasswordInput
        v-model="password"
        :label="t('auth.email.password')"
        autocomplete="new-password"
      />
      <p class="auth__hint">{{ t('auth.register.passwordHint') }}</p>
      <p v-if="formError" class="auth__error" role="alert">{{ formError }}</p>
      <button type="submit" class="auth__submit" :disabled="submitting">
        {{ submitting ? t('auth.register.submitting') : t('auth.register.submit') }}
      </button>
    </form>

    <template #footer>
      {{ t('auth.signin.question') }}
      <RouterLink class="auth__link" :to="{ name: 'login' }">{{
        t('auth.signin.action')
      }}</RouterLink>
    </template>
  </AuthLayout>
</template>

<style scoped lang="scss">
@use './auth';
</style>
