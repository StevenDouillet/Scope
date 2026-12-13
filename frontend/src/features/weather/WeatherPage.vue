<script setup lang="ts">
import PageHeader from '@/components/layout/PageHeader.vue';
import MigrationPending from '@/components/ui/MigrationPending.vue';
</script>

<template>
  <PageHeader title="Météo" />
  <MigrationPending :phase="5" />
</template>
