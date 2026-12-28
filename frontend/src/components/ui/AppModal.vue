<script setup lang="ts">
import { useEventListener } from '@/composables/useEventListener';
import { t } from '@/i18n';

defineProps<{
  /** Titre affiché et nom accessible de la fenêtre. */
  title: string;
  /** Fenêtre large, pour une fiche complète ou une photo. */
  wide?: boolean;
}>();

const emit = defineEmits<{
  close: [];
}>();

defineSlots<{
  default: () => unknown;
}>();

useEventListener(window, 'keydown', (event: KeyboardEvent) => {
  if (event.key === 'Escape') emit('close');
});

/** Ferme seulement sur un clic dans le fond, pas dans la fenêtre. */
function onBackdropClick(event: MouseEvent): void {
  if (event.target === event.currentTarget) emit('close');
}
</script>

<template>
  <Teleport to="body">
    <div class="overlay" @click="onBackdropClick">
      <div
        class="modal"
        :class="{ 'modal--wide': wide }"
        role="dialog"
        aria-modal="true"
        :aria-label="title"
      >
        <header class="modal__header">
          <h2>{{ title }}</h2>
          <button
            type="button"
            class="modal__close"
            :aria-label="t('common.close')"
            @click="emit('close')"
          >
            ✕
          </button>
        </header>
        <slot />
      </div>
    </div>
  </Teleport>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.overlay {
  position: fixed;
  inset: 0;
  z-index: 50;
  display: grid;
  place-items: center;
  padding: 20px;
  background: var(--modal-backdrop);
  animation: fade $duration-base $easing-base;
}

.modal {
  width: min($modal-width, 100%);
  max-height: calc(100vh - 40px);
  overflow: auto;
  background: var(--card-background);
  border: $border-width solid var(--color-border-strong);
  border-radius: $radius-xl;
  padding: 22px;
  box-shadow: 0 20px 60px var(--modal-shadow-color);
}

.modal--wide {
  width: min($modal-width-wide, 100%);
}

// Mobile : panneau qui monte du bas de l'écran, à portée de pouce.
@include below($breakpoint-mobile) {
  .overlay {
    place-items: end stretch;
    padding: 0;
  }

  .modal {
    width: 100%;
    max-height: 92dvh;
    border-radius: $radius-xl $radius-xl 0 0;
    border-bottom: 0;
    padding: $space-18 $space-16 calc(#{$space-18} + #{$safe-area-bottom});
    animation: sheet-in $duration-page $easing-base;
  }
}

@keyframes sheet-in {
  from {
    transform: translateY(24px);
    opacity: 0;
  }
}

.modal__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $space-18;

  h2 {
    margin: 0;
  }
}

.modal__close {
  padding: $space-4 $space-9;
  font-size: $font-size-12;
}

@keyframes fade {
  from {
    opacity: 0;
  }
}
</style>
