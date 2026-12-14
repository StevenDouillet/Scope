<script setup lang="ts">
import AppIcon from '@/components/ui/AppIcon.vue';
import type { IconName } from '@/components/ui/icons';
import ScopeLogo from '@/components/ui/ScopeLogo.vue';
import ScopeWordmark from '@/components/ui/ScopeWordmark.vue';
import LoginBackground from './LoginBackground.vue';

/**
 * Cadre commun des pages hors session (connexion, inscription, mot de passe oublié,
 * liens reçus par e-mail) : fond animé, carte, logo, titre et texte d'introduction.
 * Le formulaire va dans le slot par défaut, le lien de bas de carte dans `footer`.
 */
defineProps<{
  title: string;
  tagline?: string;
  /** Pictogramme affiché au-dessus du titre (ex. « e-mail envoyé »). */
  icon?: IconName;
}>();
</script>

<template>
  <div class="auth">
    <LoginBackground />
    <section class="auth__card" aria-labelledby="auth-title">
      <div class="auth__brand"><ScopeLogo :size="44" /><ScopeWordmark :size="44" /></div>
      <span v-if="icon" class="auth__badge"><AppIcon :name="icon" :size="26" /></span>
      <h1 id="auth-title" class="auth__title">{{ title }}</h1>
      <p v-if="tagline" class="muted auth__text">{{ tagline }}</p>
      <slot />
      <p v-if="$slots.footer" class="auth__footer"><slot name="footer" /></p>
    </section>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.auth {
  position: relative;
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: $space-16;
}

.auth__card {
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

.auth__brand {
  display: flex;
  justify-content: center;
  align-items: center;
  // Logo aéré : espace au-dessus et avant le titre.
  margin: $space-14 0 $space-30;
}

.auth__badge {
  display: grid;
  place-items: center;
  width: 52px;
  height: 52px;
  margin: 0 auto $space-16;
  border-radius: 50%;
  color: var(--color-primary-light);
  background: var(--color-primary-subtle);
}

.auth__title {
  font-size: $font-size-29;
}

.auth__text {
  margin: $space-6 0 $space-24;
}

.auth__footer {
  margin: $space-24 0 0;
  color: var(--color-text-secondary);
  font-size: $font-size-13;
}
</style>
