<script setup lang="ts">
import { storeToRefs } from 'pinia';
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import AppIcon from '@/components/ui/AppIcon.vue';
import { t } from '@/i18n';
import { platform } from '@/platform/platformAdapter';
import { redirectTarget } from '@/router/guards';
import { authApi } from '@/services/api/authApi';
import { useSessionStore } from '@/stores/session';
import AuthLayout from './AuthLayout.vue';
import { authErrorMessage, isPlausibleEmail, problemCode } from './authErrors';
import GoogleMark from './GoogleMark.vue';
import PasswordInput from './PasswordInput.vue';
import { passwordAccountsEnabled } from './passwordAccounts';

const session = useSessionStore();
const { error: googleError, status } = storeToRefs(session);
const route = useRoute();
const router = useRouter();

const email = ref(typeof route.query.email === 'string' ? route.query.email : '');
const password = ref('');
const remember = ref(true);
/** La page Nouvel onglet de l'extension reste toujours connectée. */
const canChooseRemember = platform().target === 'web';
const submitting = ref(false);
const formError = ref<string | null>(null);
const notVerified = ref(false);
const resent = ref(false);
/** Comptes par e-mail ouverts ? `null` tant que le backend n'a pas répondu (rien n'est affiché). */
const passwordAccounts = ref<boolean | null>(null);

onMounted(async () => {
  passwordAccounts.value = await passwordAccountsEnabled();
});

const forgotLink = computed(() => ({
  name: 'forgot-password',
  query: email.value.trim() ? { email: email.value.trim() } : {},
}));

// Connexion réussie (mot de passe, ou Google dans l'extension) : retour à la page demandée.
watch(status, (value) => {
  if (value === 'authenticated') void router.replace(redirectTarget(route.query.redirect));
});

async function submit(): Promise<void> {
  formError.value = null;
  notVerified.value = false;
  resent.value = false;
  if (!email.value.trim() || !password.value) {
    formError.value = t('auth.errors.required');
    return;
  }
  if (!isPlausibleEmail(email.value)) {
    formError.value = t('auth.errors.invalidEmail');
    return;
  }
  submitting.value = true;
  try {
    await session.signInWithPassword(
      email.value,
      password.value,
      !canChooseRemember || remember.value,
    );
  } catch (e) {
    notVerified.value = problemCode(e) === 'email-not-verified';
    formError.value = authErrorMessage(e);
  } finally {
    submitting.value = false;
  }
}

async function resendVerification(): Promise<void> {
  try {
    await authApi.resendVerification(email.value.trim());
    resent.value = true;
  } catch (e) {
    formError.value = authErrorMessage(e);
  }
}
</script>

<template>
  <AuthLayout :title="t('auth.title')" :tagline="t('auth.tagline')">
    <button
      type="button"
      class="auth__google"
      :disabled="!session.isGoogleConfigured"
      @click="session.signInWithGoogle()"
    >
      <GoogleMark />{{ t('auth.google') }}
    </button>
    <p v-if="!session.isGoogleConfigured" class="auth__error auth__google-error" role="alert">
      {{ t('auth.googleNotConfigured') }}
    </p>
    <p v-else-if="googleError" class="auth__error auth__google-error" role="alert">
      {{ googleError }}
    </p>

    <template v-if="passwordAccounts">
      <div class="auth__divider">
        <span>{{ t('auth.or') }}</span>
      </div>

      <form class="auth__form" autocomplete="on" novalidate @submit.prevent="submit">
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
          autocomplete="current-password"
        />
        <div class="auth__options">
          <label v-if="canChooseRemember" class="auth__remember">
            <input v-model="remember" type="checkbox" />{{ t('auth.email.remember') }}
          </label>
          <RouterLink class="auth__link" :to="forgotLink">{{ t('auth.email.forgot') }}</RouterLink>
        </div>
        <p v-if="formError" class="auth__error" role="alert">{{ formError }}</p>
        <button
          v-if="notVerified && !resent"
          type="button"
          class="auth__link"
          @click="resendVerification"
        >
          {{ t('auth.verify.resend') }}
        </button>
        <p v-if="resent" class="auth__notice" role="status">{{ t('auth.verify.resent') }}</p>
        <button type="submit" class="auth__submit" :disabled="submitting">
          {{ submitting ? t('auth.email.submitting') : t('auth.email.submit') }}
        </button>
      </form>
    </template>

    <template v-if="passwordAccounts" #footer>
      {{ t('auth.signup.question') }}
      <RouterLink class="auth__link" :to="{ name: 'register' }">{{
        t('auth.signup.action')
      }}</RouterLink>
    </template>
  </AuthLayout>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;
@use './auth';

.auth__google-error {
  margin-top: $space-12;
}
</style>
