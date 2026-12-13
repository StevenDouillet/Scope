<script setup lang="ts">
import { computed } from 'vue';
import PageHeader from '@/components/layout/PageHeader.vue';
import MigrationPending from '@/components/ui/MigrationPending.vue';
import { useSessionStore } from '@/stores/session';
import { greeting } from '@/utils/greeting';

const session = useSessionStore();
// « Bonjour Steven » : formule selon l'heure, prénom issu du compte Google.
const title = computed(() => [greeting(new Date()), session.firstName].filter(Boolean).join(' '));
</script>

<template>
  <PageHeader :title="title" />
  <MigrationPending :phase="4" />
</template>
