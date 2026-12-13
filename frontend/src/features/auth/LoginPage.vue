<script setup lang="ts">
import { storeToRefs } from 'pinia';
import { ref } from 'vue';
import AppIcon from '@/components/ui/AppIcon.vue';
import ScopeLogo from '@/components/ui/ScopeLogo.vue';
import ScopeWordmark from '@/components/ui/ScopeWordmark.vue';
import { t } from '@/i18n';
import { useSessionStore } from '@/stores/session';
import GoogleMark from './GoogleMark.vue';
import LoginBackground from './LoginBackground.vue';

const session = useSessionStore();
const { error } = storeToRefs(session);

// Connexion par e-mail : formulaire prêt, en attente de son endpoint côté serveur.
const email = ref('');
const password = ref('');
const remember = ref(true);
const showPassword = ref(false);
const emailNotice = ref(false);

function announceEmailSignIn(): void {
  emailNotice.value = true;
}
</script>

<template>
  <div class="login">
    <LoginBackground />
    <section class="login__card" aria-labelledby="login-title">
      <div class="login__brand"><ScopeLogo :size="44" /><ScopeWordmark :size="44" /></div>
      <h1 id="login-title" class="login__title">{{ t('auth.title') }}</h1>
      <p class="muted login__text">{{ t('auth.tagline') }}</p>

      <button
        type="button"
        class="login__google"
        :disabled="!session.isGoogleConfigured"
        @click="session.signInWithGoogle()"
      >
        <GoogleMark />{{ t('auth.google') }}
      </button>
      <p v-if="!session.isGoogleConfigured" class="login__error" role="alert">
        {{ t('auth.googleNotConfigured') }}
      </p>
      <p v-else-if="error" class="login__error" role="alert">{{ error }}</p>

      <div class="login__divider">
        <span>{{ t('auth.or') }}</span>
      </div>

      <form class="login__form" autocomplete="on" @submit.prevent="announceEmailSignIn">
        <label class="login__field">
          <AppIcon name="mail" class="login__field-icon" />
          <input
            v-model="email"
            type="email"
            autocomplete="email"
            :placeholder="t('auth.email.address')"
            :aria-label="t('auth.email.address')"
          />
        </label>
        <label class="login__field">
          <AppIcon name="lock" class="login__field-icon" />
          <input
            v-model="password"
            :type="showPassword ? 'text' : 'password'"
            autocomplete="current-password"
            :placeholder="t('auth.email.password')"
            :aria-label="t('auth.email.password')"
          />
          <button
            type="button"
            class="login__reveal"
            :aria-label="showPassword ? t('auth.email.hidePassword') : t('auth.email.showPassword')"
            :aria-pressed="showPassword"
            @click="showPassword = !showPassword"
          >
            <AppIcon :name="showPassword ? 'eyeOff' : 'eye'" />
          </button>
        </label>
        <div class="login__options">
          <label class="login__remember">
            <input v-model="remember" type="checkbox" />{{ t('auth.email.remember') }}
          </label>
          <button type="button" class="login__link" @click="announceEmailSignIn">
            {{ t('auth.email.forgot') }}
          </button>
        </div>
        <button type="submit" class="login__submit">{{ t('auth.email.submit') }}</button>
        <p v-if="emailNotice" class="login__notice" role="status">{{ t('auth.email.soon') }}</p>
      </form>

      <p class="login__signup">
        {{ t('auth.signup.question') }}
        <button type="button" class="login__link" @click="announceEmailSignIn">
          {{ t('auth.signup.action') }}
        </button>
      </p>
    </section>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.login {
  position: relative;
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: $space-16;
}

.login__card {
  position: relative;
  width: min(440px, 100%);
  display: flex;
  flex-direction: column;
  padding: $space-30 $space-30 $space-24;
  text-align: center;
  background: var(--login-card-background);
  border: $border-width solid var(--login-card-border);
  border-radius: 20px;
  box-shadow:
    0 30px 80px var(--modal-shadow-color),
    0 0 0 1px var(--color-primary-subtle) inset;
  backdrop-filter: blur(18px);
  animation: card-in 0.5s $easing-base both;

  @media (prefers-reduced-motion: reduce) {
    animation: none;
  }
}

@keyframes card-in {
  from {
    opacity: 0;
    transform: translateY(12px) scale(0.98);
  }
}

.login__brand {
  display: flex;
  justify-content: center;
  align-items: center;
  // Logo aéré : espace au-dessus et avant le titre.
  margin: $space-14 0 $space-30;
}

.login__title {
  font-size: $font-size-29;
}

.login__text {
  margin: $space-6 0 $space-24;
}

%login-button {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-10;
  width: 100%;
  padding: $space-12 $space-16;
  border-radius: $radius-lg;
  font-weight: $font-weight-semibold;
  transition:
    border-color $duration-base,
    background $duration-base,
    transform $duration-fast,
    filter $duration-base;

  &:active:not(:disabled) {
    transform: translateY(1px);
  }

  &:disabled {
    cursor: not-allowed;
    opacity: 0.5;
  }
}

.login__google {
  @extend %login-button;
  background: var(--color-surface-raised);
  border: $border-width solid var(--color-border-stronger);
  color: var(--color-text-primary);

  &:hover:not(:disabled) {
    border-color: var(--color-primary);
    background: var(--sidebar-active-item-background);
  }
}

.login__divider {
  display: flex;
  align-items: center;
  gap: $space-14;
  margin: $space-24 0;
  color: var(--color-text-muted);
  font-size: $font-size-13;

  &::before,
  &::after {
    content: '';
    flex: 1;
    height: 1px;
    background: var(--color-border);
  }
}

.login__form {
  display: flex;
  flex-direction: column;
  gap: $space-12;
}

.login__field {
  position: relative;
  display: flex;
  align-items: center;

  input {
    width: 100%;
    padding: $space-12 $space-12 $space-12 42px;
    border-radius: $radius-lg;
  }
}

.login__field-icon {
  position: absolute;
  left: $space-14;
  color: var(--color-text-muted);
  pointer-events: none;
}

.login__reveal {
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

.login__options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: $space-12;
  font-size: $font-size-13;
}

.login__remember {
  display: flex;
  align-items: center;
  gap: $space-8;
  color: var(--color-text-secondary);
  cursor: pointer;
}

.login__link {
  padding: 0;
  background: none;
  border: 0;
  color: var(--color-primary);
  font-weight: $font-weight-semibold;

  &:hover {
    color: var(--color-primary-light);
    text-decoration: underline;
  }
}

.login__submit {
  @extend %login-button;
  margin-top: $space-4;
  border: 0;
  color: var(--color-primary-ink);
  background: linear-gradient(135deg, var(--color-primary-light), var(--color-primary));
  font-weight: $font-weight-bold;

  &:hover {
    filter: brightness(1.08);
  }
}

.login__notice {
  margin: 0;
  color: var(--color-info);
  font-size: $font-size-13;
}

.login__error {
  margin: $space-12 0 0;
  color: var(--color-danger-text);
  font-size: $font-size-13;
}

.login__signup {
  margin: $space-24 0 0;
  color: var(--color-text-secondary);
  font-size: $font-size-13;
}
</style>
