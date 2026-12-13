<script setup lang="ts">
/**
 * Fond animé de la page de connexion, entièrement en CSS (aucune image) :
 * - des halos de lumière qui se promènent chacun sur leur propre trajet et
 *   respirent doucement ;
 * - un faisceau qui balaie le quadrillage et l'éclaire sur son passage.
 * Toute l'animation est coupée si l'utilisateur a demandé à réduire les mouvements.
 */
</script>

<template>
  <div class="login-background" aria-hidden="true">
    <span class="login-background__glow login-background__glow--one"></span>
    <span class="login-background__glow login-background__glow--two"></span>
    <span class="login-background__glow login-background__glow--three"></span>
    <span class="login-background__glow login-background__glow--four"></span>
    <div class="login-background__grid"></div>
    <div class="login-background__grid login-background__grid--lit"></div>
  </div>
</template>

<style scoped lang="scss">
.login-background {
  position: fixed;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
  background:
    radial-gradient(ellipse at 50% 120%, var(--color-primary-subtle), transparent 60%),
    var(--color-background);
}

.login-background__glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  will-change: transform, opacity;

  &--one {
    width: 520px;
    height: 520px;
    left: -120px;
    top: 45%;
    background: var(--login-glow-primary);
    opacity: 0.45;
    animation:
      roam-one 16s ease-in-out infinite alternate,
      breathe 7s ease-in-out infinite;
  }

  &--two {
    width: 460px;
    height: 460px;
    right: -100px;
    top: -80px;
    background: var(--login-glow-secondary);
    opacity: 0.32;
    animation:
      roam-two 19s ease-in-out infinite alternate,
      breathe 9s ease-in-out -3s infinite;
  }

  &--three {
    width: 360px;
    height: 360px;
    right: 18%;
    bottom: -140px;
    background: var(--login-glow-primary);
    opacity: 0.3;
    animation:
      roam-three 14s ease-in-out infinite alternate,
      breathe 8s ease-in-out -5s infinite;
  }

  &--four {
    width: 300px;
    height: 300px;
    left: 30%;
    top: 12%;
    background: var(--login-glow-secondary);
    opacity: 0.22;
    animation:
      roam-four 22s ease-in-out infinite alternate,
      breathe 6s ease-in-out -2s infinite;
  }
}

// Quadrillage très léger, estompé vers les bords.
.login-background__grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(var(--color-border) 1px, transparent 1px),
    linear-gradient(90deg, var(--color-border) 1px, transparent 1px);
  background-size: 56px 56px;
  opacity: 0.18;
  mask-image: radial-gradient(ellipse at center, #000 20%, transparent 70%);

  // Même quadrillage, plus lumineux, visible seulement sous le faisceau qui le balaie.
  &--lit {
    background-image:
      linear-gradient(var(--login-wave) 1px, transparent 1px),
      linear-gradient(90deg, var(--login-wave) 1px, transparent 1px);
    opacity: 0.35;
    mask-image: radial-gradient(circle, #000, transparent 70%);
    mask-size: 520px 520px;
    mask-repeat: no-repeat;
    animation: sweep 11s ease-in-out infinite;
  }
}

@keyframes roam-one {
  50% {
    transform: translate(22vw, -18vh) scale(1.15);
  }

  to {
    transform: translate(8vw, -38vh) scale(0.95);
  }
}

@keyframes roam-two {
  50% {
    transform: translate(-26vw, 20vh) scale(1.2);
  }

  to {
    transform: translate(-10vw, 40vh) scale(1);
  }
}

@keyframes roam-three {
  50% {
    transform: translate(-30vw, -22vh) scale(0.9);
  }

  to {
    transform: translate(12vw, -10vh) scale(1.2);
  }
}

@keyframes roam-four {
  50% {
    transform: translate(28vw, 30vh) scale(1.3);
  }

  to {
    transform: translate(-18vw, 18vh) scale(1);
  }
}

@keyframes breathe {
  50% {
    filter: blur(110px) brightness(1.35);
  }
}

@keyframes sweep {
  from {
    mask-position: -520px 10vh;
  }

  to {
    mask-position: calc(100vw + 520px) 70vh;
  }
}

@media (prefers-reduced-motion: reduce) {
  .login-background__glow,
  .login-background__grid--lit {
    animation: none;
  }

  .login-background__grid--lit {
    display: none;
  }
}
</style>
