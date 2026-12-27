<script setup lang="ts">
import { nextTick, ref, useTemplateRef } from 'vue';
import DeadlineBadge from '@/components/ui/DeadlineBadge.vue';
import TagChip from '@/features/workitems/TagChip.vue';
import { t } from '@/i18n';
import type { Project, ProjectStatus } from '@/services/api/projectsApi';
import { remainingSteps } from './projectSteps';
import {
  PROJECT_STATUSES,
  PROJECT_TITLE_MAX_LENGTH,
  SUBTASK_TITLE_MAX_LENGTH,
} from './projectStatuses';

const props = defineProps<{
  project: Project;
  /** Étiquette filtrée, pour surligner la puce correspondante. */
  activeTag: string | null;
}>();

const emit = defineEmits<{
  setStatus: [status: ProjectStatus];
  rename: [title: string];
  edit: [];
  remove: [];
  addSubtask: [title: string];
  toggleSubtask: [subtaskId: string];
  renameSubtask: [subtaskId: string, title: string];
  removeSubtask: [subtaskId: string];
  toggleTag: [key: string];
}>();

/** Élément en cours de renommage : `'title'` ou identifiant de sous-tâche. */
const editing = ref<string | null>(null);
const draft = ref('');
const newSubtask = ref('');
/** « ＋ Ajouter des étapes » cliqué sur un projet sans sous-tâche. */
const open = ref(false);
const editInput = useTemplateRef<HTMLInputElement[]>('editInput');

async function startEditing(target: string, text: string): Promise<void> {
  draft.value = text;
  editing.value = target;
  await nextTick();
  const input = editInput.value?.[0];
  input?.focus();
  input?.select();
}

function commit(): void {
  const target = editing.value;
  if (!target) return;
  editing.value = null;
  if (target === 'title') emit('rename', draft.value);
  else emit('renameSubtask', target, draft.value);
}

function submitSubtask(): void {
  if (!newSubtask.value.trim()) return;
  emit('addSubtask', newSubtask.value);
  newSubtask.value = '';
}

function confirmRemove(): void {
  if (window.confirm(t('projects.confirmDelete', { title: props.project.title }))) emit('remove');
}

function onStatusChange(event: Event): void {
  emit('setStatus', (event.target as HTMLSelectElement).value as ProjectStatus);
}
</script>

<template>
  <article class="project" :class="`project--${project.status.toLowerCase()}`">
    <div class="project__top">
      <select
        class="project__status"
        :value="project.status"
        :aria-label="t('projects.statusLabel')"
        @change="onStatusChange"
      >
        <option v-for="status in PROJECT_STATUSES" :key="status.value" :value="status.value">
          {{ status.label }}
        </option>
      </select>
      <span class="project__tools">
        <button
          type="button"
          :aria-label="t('common.edit')"
          :title="t('common.editWithDeadline')"
          @click="emit('edit')"
        >
          ✎
        </button>
        <button type="button" :aria-label="t('projects.delete')" @click="confirmRemove">✕</button>
      </span>
    </div>

    <input
      v-if="editing === 'title'"
      ref="editInput"
      v-model="draft"
      class="project__edit project__edit--title"
      :aria-label="t('projects.titleLabel')"
      :maxlength="PROJECT_TITLE_MAX_LENGTH"
      @blur="commit"
      @keydown.enter="commit"
      @keydown.esc="editing = null"
    />
    <h3
      v-else
      :title="t('common.doubleClickToEdit')"
      @dblclick="startEditing('title', project.title)"
    >
      {{ project.title }}
    </h3>

    <div v-if="project.tags.length || project.deadline" class="project__tags">
      <DeadlineBadge
        v-if="project.deadline"
        :deadline="project.deadline"
        :muted="project.status === 'DONE'"
      />
      <TagChip
        v-for="tag in project.tags"
        :key="tag.key"
        :tag="tag"
        :active="activeTag === tag.key"
        @toggle="emit('toggleTag', $event)"
      />
    </div>

    <div v-if="project.progress.total" class="project__progress">
      <div class="bar"><i :style="{ width: `${String(project.progress.percent)}%` }"></i></div>
      <small class="tabular">{{ project.progress.done }}/{{ project.progress.total }}</small>
    </div>

    <template v-if="open || project.progress.total">
      <ul class="project__subtasks">
        <li
          v-for="subtask in project.subtasks"
          :key="subtask.id"
          :class="{ 'project__subtask--done': subtask.status === 'DONE' }"
        >
          <input
            type="checkbox"
            :checked="subtask.status === 'DONE'"
            :aria-label="subtask.status === 'DONE' ? t('tasks.reopen') : t('tasks.complete')"
            @change="emit('toggleSubtask', subtask.id)"
          />
          <input
            v-if="editing === subtask.id"
            ref="editInput"
            v-model="draft"
            class="project__edit"
            :aria-label="t('projects.subtask.titleLabel')"
            :maxlength="SUBTASK_TITLE_MAX_LENGTH"
            @blur="commit"
            @keydown.enter="commit"
            @keydown.esc="editing = null"
          />
          <span v-else @dblclick="startEditing(subtask.id, subtask.title)">{{
            subtask.title
          }}</span>
          <button
            type="button"
            class="project__subtask-remove"
            :aria-label="t('projects.subtask.delete')"
            @click="emit('removeSubtask', subtask.id)"
          >
            ✕
          </button>
        </li>
      </ul>
      <form autocomplete="off" @submit.prevent="submitSubtask">
        <input
          v-model="newSubtask"
          class="project__new-subtask"
          :placeholder="t('projects.subtask.placeholder')"
          :aria-label="t('projects.subtask.new')"
          :maxlength="SUBTASK_TITLE_MAX_LENGTH"
        />
      </form>
    </template>

    <div class="project__foot">
      <button
        v-if="!open && !project.progress.total"
        type="button"
        class="project__add-steps"
        @click="open = true"
      >
        ＋ {{ t('projects.addSteps') }}
      </button>
      <span v-else>{{ remainingSteps(project.subtasks) }}</span>
      <RouterLink
        :to="{ name: 'project', params: { id: project.id } }"
        class="project__open"
        :aria-label="t('projects.board.open')"
        >{{ t('projects.board.openShort') }} →</RouterLink
      >
    </div>
  </article>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.project {
  background: var(--input-background);
  border: $border-width solid var(--color-border);
  border-radius: $radius-lg;
  padding: $space-14 $space-16;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: $space-10;
}

.project--active {
  border-color: var(--color-primary-border);
}

.project--paused {
  opacity: 0.75;
}

.project__top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.project__status {
  width: auto;
  padding: $space-3 $space-24 $space-3 $space-8;
  font-size: $font-size-11;
  font-weight: $font-weight-semibold;
  border-radius: $radius-xs;
  background-color: var(--tag-background);
  color: var(--tag-text-color);
  border-color: transparent;
  cursor: pointer;

  .project--active & {
    background-color: var(--color-primary-subtle);
    color: var(--color-primary-tag);
  }

  .project--paused & {
    background-color: var(--color-warning-subtle);
    color: var(--color-warning);
  }
}

h3 {
  margin: 0;
  font-size: $font-size-15;
  word-break: break-word;
  cursor: text;
}

.project__tags {
  display: flex;
  gap: $space-6;
  flex-wrap: wrap;
}

.project__progress {
  display: flex;
  align-items: center;
  gap: $space-10;

  .bar {
    flex: 1;
    margin: 0;
  }
}

.project__subtasks {
  list-style: none;
  margin: 0;
  padding: 0;

  li {
    display: flex;
    align-items: center;
    gap: $space-9;
    padding: 5px 0;
    font-size: $font-size-13;
    color: var(--color-text-secondary);

    &:hover .project__subtask-remove {
      opacity: 1;
    }
  }

  span {
    flex: 1;
    cursor: text;
    word-break: break-word;
  }

  input[type='checkbox'] {
    width: 15px;
    height: 15px;
  }
}

.project__subtask--done span {
  color: var(--color-text-muted);
  text-decoration: line-through;
}

.project__edit {
  flex: 1;
  padding: $space-4 $space-8;
  font-size: $font-size-13;
}

.project__edit--title {
  font-weight: $font-weight-strong;
}

// Largeur native du champ.
.project__new-subtask {
  padding: $space-6 $space-10;
  font-size: $font-size-13;
  background: transparent;
  border-style: dashed;
}

.project__tools {
  display: flex;
  gap: $space-4;
}

.project__tools button,
.project__subtask-remove {
  padding: $space-2 $space-7;
  font-size: $font-size-11;
  opacity: 0;

  &:focus-visible {
    opacity: 1;
  }
}

.project:hover .project__tools button {
  opacity: 1;
}

// Écran tactile : pas de survol, les actions restent visibles et plus grandes.
@include touch {
  .project__subtasks input[type='checkbox'] {
    width: $checkbox-size + 4px;
    height: $checkbox-size + 4px;
  }

  .project__tools button,
  .project__subtask-remove {
    opacity: 1;
    min-width: $touch-target-size - 8px;
    min-height: $touch-target-size - 8px;
    font-size: $font-size-13;
  }
}

// Pas de lien pleine largeur : le reste de la carte doit pouvoir être glissé.
.project__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $space-10;
  font-size: $font-size-12;
  color: var(--color-text-muted);
}

.project__open {
  margin-left: auto;
  padding: $space-4 0;
  color: var(--color-primary-light);
  text-decoration: none;
  white-space: nowrap;

  &:hover {
    text-decoration: underline;
  }
}

.project__add-steps {
  padding: $space-4 $space-9;
  font-size: $font-size-12;
  background: none;
  border-style: dashed;
  color: var(--color-text-muted);
}
</style>
