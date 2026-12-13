<script setup lang="ts">
import { storeToRefs } from 'pinia';
import { useSessionStore } from '@/stores/session';

const session = useSessionStore();
const { error } = storeToRefs(session);
</script>

<template>
  <div class="login">
    <section class="login__card" aria-labelledby="login-title">
      <div class="login__brand"><b>◈</b>Scope</div>
      <h1 id="login-title" class="login__title">Connexion</h1>
      <p class="muted login__text">Ton espace de travail : tâches, projets, recherche d'emploi.</p>
      <button
        type="button"
        class="primary login__button"
        :disabled="!session.isGoogleConfigured"
        @click="session.signInWithGoogle()"
      >
        Se connecter avec Google
      </button>
      <p v-if="!session.isGoogleConfigured" class="login__error" role="alert">
        Connexion Google non configurée (VITE_GOOGLE_CLIENT_ID).
      </p>
      <p v-else-if="error" class="login__error" role="alert">{{ error }}</p>
    </section>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.login {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: $space-16;
}

.login__card {
  width: min(380px, 100%);
  background: var(--card-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  padding: $space-30;
  text-align: center;
}

.login__brand {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: $space-8;
  font-size: $font-size-23;
  font-weight: $font-weight-heavy;
  letter-spacing: $letter-spacing-tight;
  margin-bottom: $space-24;

  b {
    color: var(--color-primary);
  }
}

.login__title {
  font-size: $font-size-22;
}

.login__text {
  margin-bottom: $space-24;
}

.login__button {
  width: 100%;

  &:disabled {
    cursor: not-allowed;
    opacity: 0.5;
  }
}

.login__error {
  margin: $space-14 0 0;
  color: var(--color-danger-text);
  font-size: $font-size-13;
}
</style>
