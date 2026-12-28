<script setup lang="ts" generic="K extends string">
import { nextTick, ref } from 'vue';
import { useEventListener } from '@/composables/useEventListener';

/** Bouton qui ouvre une courte liste d'actions. Flèches, Échap et clic extérieur gérés. */
defineProps<{
  /** Nom du bouton, pour les lecteurs d'écran. */
  label: string;
  items: readonly { value: K; label: string; icon?: string; danger?: boolean }[];
  primary?: boolean;
}>();
const emit = defineEmits<{ select: [value: K] }>();

const open = ref(false);
const root = ref<HTMLElement | null>(null);
const trigger = ref<HTMLButtonElement | null>(null);

const entries = (): HTMLButtonElement[] => [
  ...(root.value?.querySelectorAll<HTMLButtonElement>('[role="menuitem"]') ?? []),
];

async function toggle(): Promise<void> {
  open.value = !open.value;
  if (!open.value) return;
  await nextTick();
  entries()[0]?.focus();
}

function close(): void {
  open.value = false;
  trigger.value?.focus();
}

function choose(value: K): void {
  close();
  emit('select', value);
}

function move(offset: number): void {
  const all = entries();
  const current = all.findIndex((entry) => entry === document.activeElement);
  all[(current + offset + all.length) % all.length]?.focus();
}

useEventListener(window, 'pointerdown', (event: PointerEvent) => {
  if (!root.value?.contains(event.target as Node)) open.value = false;
});
</script>

<template>
  <div
    ref="root"
    class="menu"
    @keydown.esc.stop="close"
    @keydown.down.prevent="move(1)"
    @keydown.up.prevent="move(-1)"
    @keydown.tab="open = false"
  >
    <button
      ref="trigger"
      type="button"
      :class="{ primary }"
      :aria-label="label"
      aria-haspopup="menu"
      :aria-expanded="open"
      @click="toggle"
    >
      <slot>{{ label }}</slot>
    </button>
    <div v-if="open" class="menu__list" role="menu" :aria-label="label">
      <button
        v-for="item in items"
        :key="item.value"
        type="button"
        role="menuitem"
        :class="{ 'menu__item--danger': item.danger }"
        @click="choose(item.value)"
      >
        <span v-if="item.icon" aria-hidden="true">{{ item.icon }}</span>{{ item.label }}
      </button>
    </div>
  </div>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.menu {
  position: relative;
}

.menu__list {
  position: absolute;
  top: calc(100% + $space-6);
  right: 0;
  z-index: 15;
  display: grid;
  min-width: 210px;
  padding: $space-6;
  background: var(--color-surface-raised);
  border: $border-width solid var(--color-border-stronger);
  border-radius: $radius-column;
  box-shadow: 0 12px 32px var(--modal-shadow-color);

  // Téléphone : posé au-dessus de la barre d'onglets, sous le pouce et jamais coupé.
  @include below($breakpoint-mobile) {
    position: fixed;
    inset: auto $space-12 calc(#{$tab-bar-height} + #{$safe-area-bottom} + #{$space-12});
    z-index: 25;
  }

  button {
    display: flex;
    align-items: center;
    gap: $space-10;
    padding: $space-9 $space-10;
    text-align: left;
    white-space: nowrap;
    background: none;
    border: 0;

    &:hover,
    &:focus-visible {
      background: var(--sidebar-active-item-background);
      outline: none;
    }

    @include touch {
      min-height: $touch-target-size;
    }
  }

  .menu__item--danger {
    color: var(--color-danger-text);
  }
}
</style>
