<script setup lang="ts">
import PageHeader from '@/components/layout/PageHeader.vue';
import MigrationPending from '@/components/ui/MigrationPending.vue';
import { greeting } from '@/utils/greeting';

// Le prénom viendra du compte Google (phase 2) : « Bonjour Steven ».
const title = greeting(new Date());
</script>

<template>
  <PageHeader :title="title" />
  <MigrationPending :phase="4" />
</template>
