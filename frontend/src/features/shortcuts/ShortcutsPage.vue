<script setup lang="ts">
import { useFreshData } from '@/composables/useFreshData';
import { computed, ref } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import AppCard from '@/components/ui/AppCard.vue';
import ShortcutForm from './ShortcutForm.vue';
import ShortcutTile from './ShortcutTile.vue';
import { useShortcuts } from './useShortcuts';

const { shortcuts, loaded, loadError, load, add, remove, move } = useShortcuts();

const editMode = ref(false);
const formOpen = ref(false);
let dragId: string | null = null;

const description = computed(
  () => `${String(shortcuts.value.length)} raccourcis · glisser-déposer en mode Modifier`,
);

async function submit(name: string, url: string): Promise<void> {
  formOpen.value = false;
  await add(name, url);
}

function drop(targetId: string): void {
  if (dragId) void move(dragId, targetId);
  dragId = null;
}

useFreshData(load);
</script>

<template>
  <PageHeader title="Raccourcis" :description="loaded && !loadError ? description : undefined">
    <template #actions>
      <button type="button" class="primary" @click="formOpen = true">
        ＋ Ajouter un raccourci
      </button>
    </template>
  </PageHeader>

  <div v-if="loadError" class="box empty" role="alert">
    Impossible de charger les raccourcis. Vérifie ta connexion puis recharge la page.
  </div>
  <AppCard v-else-if="loaded" title="Raccourcis" subtitle="Alt + 1…9 pour ouvrir directement">
    <template #actions>
      <button type="button" :class="{ primary: editMode }" @click="editMode = !editMode">
        {{ editMode ? 'Terminé' : 'Modifier' }}
      </button>
    </template>

    <ShortcutForm v-if="formOpen" @add="submit" @close="formOpen = false" />

    <div class="shortcuts-page__tiles">
      <ShortcutTile
        v-for="(shortcut, index) in shortcuts"
        :key="shortcut.id"
        :shortcut="shortcut"
        :index="index"
        :editing="editMode"
        @remove="remove(shortcut.id)"
        @drag-start="dragId = shortcut.id"
        @drop="drop(shortcut.id)"
      />
      <button type="button" class="shortcuts-page__add" @click="formOpen = true">＋ Ajouter</button>
    </div>
  </AppCard>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.shortcuts-page__tiles {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: $space-14;
}

.shortcuts-page__add {
  min-height: 140px;
  border-style: dashed;
  border-radius: $radius-lg;
  background: none;
  color: var(--color-text-muted);

  &:hover {
    color: var(--color-primary-light);
  }
}
</style>
