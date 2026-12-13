<script setup lang="ts">
import { computed } from 'vue';
import AppCard from '@/components/ui/AppCard.vue';
import { daysSince, JOB_STATUSES, jobStats, needsFollowUp } from '@/features/jobsearch/jobStatuses';
import type { JobApplication } from '@/services/api/jobApplicationsApi';

const props = defineProps<{
  jobs: readonly JobApplication[];
  now: Date;
}>();

const stats = computed(() => jobStats(props.jobs, props.now));

/** Ce qui demande une action : offres, entretiens, relances ; les plus anciennes d'abord. */
const highlights = computed(() =>
  props.jobs
    .filter(
      (job) =>
        job.status === 'OFFER' || job.status === 'INTERVIEW' || needsFollowUp(job, props.now),
    )
    .sort((a, b) => a.lastActivityAt.localeCompare(b.lastActivityAt))
    .slice(0, 4),
);

const statusLabel = (job: JobApplication): string =>
  JOB_STATUSES.find((status) => status.value === job.status)?.label ?? job.status;
</script>

<template>
  <AppCard
    title="Recherche d'emploi"
    :subtitle="`${stats.sent} envoyées · ${stats.active} en cours · ${Math.round(stats.responseRate)} % de réponses`"
  >
    <template #actions>
      <button type="button" @click="$router.push({ name: 'job-search' })">Candidatures →</button>
    </template>

    <div v-for="job in highlights" :key="job.id" class="line jobs-summary__line">
      <span>
        <!-- Pas d’espace avant « · » : rendu identique à l’existant. -->
        <b>{{ job.company }}</b><small v-if="job.role">· {{ job.role }}</small>
      </span>
      <span v-if="needsFollowUp(job, now)" class="tag warn"
        >Relancer · {{ daysSince(job.lastActivityAt, now) }} j</span
      >
      <span v-else class="tag ok">{{ statusLabel(job) }}</span>
    </div>
    <p v-if="!highlights.length" class="empty">
      {{
        stats.total
          ? 'Rien à relancer pour le moment.'
          : 'Aucune candidature suivie pour le moment.'
      }}
    </p>
  </AppCard>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.jobs-summary__line {
  padding: $space-10 0;
  gap: $space-10;

  b {
    font-weight: $font-weight-semibold;
  }
}
</style>
