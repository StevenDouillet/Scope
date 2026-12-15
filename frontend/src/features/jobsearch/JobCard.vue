<script setup lang="ts">
import { computed, nextTick, ref, useTemplateRef } from 'vue';
import DeadlineBadge from '@/components/ui/DeadlineBadge.vue';
import type {
  JobApplication,
  JobApplicationChanges,
  JobApplicationStatus,
} from '@/services/api/jobApplicationsApi';
import { t } from '@/i18n';
import { intlLocale } from '@/i18n';
import { hostOf } from '@/utils/url';
import {
  COMPANY_MAX_LENGTH,
  daysSince,
  JOB_STATUSES,
  needsFollowUp,
  NOTES_MAX_LENGTH,
  ROLE_MAX_LENGTH,
} from './jobStatuses';

const props = withDefaults(
  defineProps<{
    job: JobApplication;
    /** Date de référence (tests). */
    now?: Date;
  }>(),
  { now: () => new Date() },
);

const emit = defineEmits<{
  setStatus: [status: JobApplicationStatus];
  edit: [changes: Partial<JobApplicationChanges>];
  openEditor: [];
  followUp: [];
  remove: [];
}>();

const followUp = computed(() => needsFollowUp(props.job, props.now));
const since = computed(() => daysSince(props.job.lastActivityAt, props.now));
const appliedLabel = computed(() =>
  props.job.appliedAt
    ? t('jobs.card.appliedOn', {
        date: new Date(props.job.appliedAt).toLocaleDateString(intlLocale(), {
          day: 'numeric',
          month: 'short',
        }),
      })
    : t('jobs.card.notApplied'),
);
const ago = computed(() => {
  const days = since.value;
  if (days === 0) return t('jobs.card.today');
  if (days === 1) return t('jobs.card.yesterday');
  return t('jobs.card.daysAgo', { days });
});

const editing = ref<'company' | 'role' | null>(null);
const draft = ref('');
const showNotes = ref(false);
const editInput = useTemplateRef<HTMLInputElement[]>('editInput');

async function startEditing(field: 'company' | 'role'): Promise<void> {
  draft.value = props.job[field];
  editing.value = field;
  await nextTick();
  const input = editInput.value?.[0];
  input?.focus();
  input?.select();
}

/** Le poste peut être vidé, pas l'entreprise. */
function commit(): void {
  const field = editing.value;
  if (!field) return;
  editing.value = null;
  if (field === 'role' || draft.value.trim()) emit('edit', { [field]: draft.value.trim() });
}

function confirmRemove(): void {
  if (window.confirm(t('jobs.confirmDelete', { company: props.job.company }))) emit('remove');
}

function onStatusChange(event: Event): void {
  emit('setStatus', (event.target as HTMLSelectElement).value as JobApplicationStatus);
}

function onNotesChange(event: Event): void {
  emit('edit', { notes: (event.target as HTMLTextAreaElement).value });
}
</script>

<template>
  <article
    class="job"
    :class="[`job--${job.status.toLowerCase()}`, { 'job--follow-up': followUp }]"
  >
    <div class="job__top">
      <select
        class="job__status"
        :value="job.status"
        :aria-label="t('jobs.stageLabel')"
        @change="onStatusChange"
      >
        <option v-for="status in JOB_STATUSES" :key="status.value" :value="status.value">
          {{ status.label }}
        </option>
      </select>
      <span class="job__tools">
        <button
          type="button"
          :aria-label="t('common.edit')"
          :title="t('common.editWithDeadline')"
          @click="emit('openEditor')"
        >
          ✎
        </button>
        <button type="button" :aria-label="t('jobs.delete')" @click="confirmRemove">✕</button>
      </span>
    </div>

    <input
      v-if="editing === 'company'"
      ref="editInput"
      v-model="draft"
      class="job__edit job__edit--strong"
      :aria-label="t('jobs.company')"
      :maxlength="COMPANY_MAX_LENGTH"
      @blur="commit"
      @keydown.enter="commit"
      @keydown.esc="editing = null"
    />
    <h3 v-else :title="t('common.doubleClickToEdit')" @dblclick="startEditing('company')">
      {{ job.company }}
    </h3>
    <input
      v-if="editing === 'role'"
      ref="editInput"
      v-model="draft"
      class="job__edit"
      :aria-label="t('jobs.role')"
      :maxlength="ROLE_MAX_LENGTH"
      @blur="commit"
      @keydown.enter="commit"
      @keydown.esc="editing = null"
    />
    <div
      v-else
      class="job__role"
      :title="t('common.doubleClickToEdit')"
      @dblclick="startEditing('role')"
    >
      {{ job.role || t('jobs.card.noRole') }}
    </div>

    <div v-if="job.deadline">
      <DeadlineBadge :deadline="job.deadline" :muted="job.status === 'REJECTED'" :now="now" />
    </div>

    <div class="job__meta">
      <small>{{ appliedLabel }}</small>
      <small>· {{ t('jobs.card.lastActivity', { ago }) }}</small>
    </div>

    <div v-if="followUp" class="job__follow-up">
      <span class="tag warn">{{ t('jobs.card.followUp', { days: since }) }}</span>
      <button type="button" @click="emit('followUp')">{{ t('jobs.card.followedUp') }}</button>
    </div>

    <div class="job__actions">
      <a v-if="job.url" :href="job.url" target="_blank" rel="noreferrer">{{ hostOf(job.url) }} ↗</a>
      <button type="button" class="job__notes-button" @click="showNotes = !showNotes">
        {{ job.notes ? `✎ ${t('jobs.notes')}` : `＋ ${t('jobs.notes')}` }}
      </button>
    </div>

    <textarea
      v-if="showNotes"
      rows="3"
      :aria-label="t('jobs.notes')"
      :maxlength="NOTES_MAX_LENGTH"
      :placeholder="t('jobs.notesPlaceholder')"
      :value="job.notes"
      @change="onNotesChange"
    ></textarea>
    <p v-else-if="job.notes" class="job__notes">{{ job.notes }}</p>
  </article>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.job {
  background: var(--input-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  padding: $space-14 $space-16;
  display: flex;
  flex-direction: column;
  gap: $space-8;
  min-width: 0;

  &:hover .job__tools button {
    opacity: 1;
  }
}

.job--interview,
.job--offer {
  border-color: var(--color-primary-border);
}

.job--follow-up {
  border-color: var(--color-warning-border);
}

.job--rejected {
  opacity: 0.6;
}

.job__top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.job__status {
  width: auto;
  padding: $space-3 $space-24 $space-3 $space-8;
  font-size: $font-size-11;
  font-weight: $font-weight-semibold;
  border-radius: $radius-xs;
  background-color: var(--tag-background);
  color: var(--tag-text-color);
  border-color: transparent;
  cursor: pointer;

  .job--applied & {
    background-color: var(--color-info-subtle);
    color: var(--color-info);
  }

  .job--interview & {
    background-color: var(--color-primary-subtle);
    color: var(--color-primary-tag);
  }

  .job--offer & {
    background-color: var(--color-success-subtle);
    color: var(--color-success-text);
  }

  .job--rejected & {
    background-color: var(--color-rejected-subtle);
    color: var(--color-rejected);
  }
}

h3 {
  margin: 0;
  font-size: $font-size-16;
  cursor: text;
  word-break: break-word;

  .job--rejected & {
    text-decoration: line-through;
  }
}

.job__role {
  color: var(--color-text-secondary);
  margin-top: -$space-4;
  cursor: text;
  word-break: break-word;
}

.job__meta {
  display: flex;
  flex-wrap: wrap;
  gap: $space-4;
}

.job__follow-up {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $space-8;
  flex-wrap: wrap;
}

.job__follow-up button,
.job__notes-button {
  padding: $space-4 $space-9;
  font-size: $font-size-12;
}

.job__actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $space-8;

  a {
    color: var(--color-primary-light);
    font-size: $font-size-13;
    text-decoration: none;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;

    &:hover {
      text-decoration: underline;
    }
  }
}

.job__notes-button {
  margin-left: auto;
  background: none;
  color: var(--color-text-muted);
}

textarea {
  width: 100%;
  font-size: $font-size-13;
  resize: vertical;
}

.job__notes {
  margin: 0;
  font-size: $font-size-13;
  color: var(--color-text-secondary);
  white-space: pre-wrap;
  word-break: break-word;
}

.job__edit {
  padding: $space-4 $space-8;
}

.job__edit--strong {
  font-weight: $font-weight-strong;
}

.job__tools {
  display: flex;
  gap: $space-4;

  button {
    padding: $space-2 $space-7;
    font-size: $font-size-11;
    opacity: 0;

    &:focus-visible {
      opacity: 1;
    }
  }
}

// Écran tactile : pas de survol, les actions restent visibles et plus grandes.
@include touch {
  .job__tools button {
    opacity: 1;
    min-width: $touch-target-size - 8px;
    min-height: $touch-target-size - 8px;
    font-size: $font-size-13;
  }
}
</style>
