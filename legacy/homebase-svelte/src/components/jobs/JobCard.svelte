<script lang="ts">
  import { daysSince, JOB_STATUSES, needsFollowUp } from '../../lib/domain/jobs';
  import type { JobApplication, JobStatus } from '../../lib/models';
  import { jobsStore } from '../../lib/stores/jobs.svelte';
  import { ui } from '../../lib/stores/ui.svelte';
  import { hostOf } from '../../lib/utils/url';
  import DeadlineBadge from '../ui/DeadlineBadge.svelte';

  interface Props {
    job: JobApplication;
  }

  let { job }: Props = $props();

  const followUp = $derived(needsFollowUp(job));
  const since = $derived(daysSince(job.updated));
  const appliedLabel = $derived(
    job.appliedAt
      ? `Postulé le ${new Date(job.appliedAt).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' })}`
      : 'Pas encore postulé',
  );
  const ago = (n: number) => (n === 0 ? "aujourd'hui" : n === 1 ? 'hier' : `il y a ${n} j`);

  let editing = $state<'company' | 'role' | null>(null);
  let draft = $state('');
  let showNotes = $state(false);

  function startEdit(field: 'company' | 'role') {
    draft = job[field];
    editing = field;
  }

  function commit() {
    if (!editing) return;
    if (editing === 'role' || draft.trim()) jobsStore.edit(job.id, { [editing]: draft.trim() });
    editing = null;
  }

  function onKey(e: KeyboardEvent) {
    if (e.key === 'Enter') commit();
    if (e.key === 'Escape') editing = null;
  }

  function autofocus(node: HTMLInputElement) {
    node.focus();
    node.select();
  }
</script>

<article class="job {job.status}" class:followup={followUp}>
  <div class="top">
    <select
      class="status"
      value={job.status}
      aria-label="Étape de la candidature"
      onchange={(e) => jobsStore.setStatus(job.id, e.currentTarget.value as JobStatus)}
    >
      {#each JOB_STATUSES as s (s.value)}<option value={s.value}>{s.label}</option>{/each}
    </select>
    <span class="tools">
      <button
        class="edit-btn"
        aria-label="Modifier"
        title="Modifier / deadline"
        onclick={() => (ui.editing = { kind: 'job', id: job.id })}
      >
        ✎
      </button>
      <button
        class="del"
        aria-label="Supprimer la candidature"
        onclick={() => {
          if (confirm(`Supprimer la candidature « ${job.company} » ?`)) jobsStore.remove(job.id);
        }}
      >
        ✕
      </button>
    </span>
  </div>

  {#if editing === 'company'}
    <input class="edit strong" bind:value={draft} onblur={commit} onkeydown={onKey} use:autofocus />
  {:else}
    <h3 ondblclick={() => startEdit('company')} title="Double-clic pour modifier">{job.company}</h3>
  {/if}
  {#if editing === 'role'}
    <input class="edit" bind:value={draft} onblur={commit} onkeydown={onKey} use:autofocus />
  {:else}
    <!-- svelte-ignore a11y_no_static_element_interactions -->
    <div class="role" ondblclick={() => startEdit('role')} title="Double-clic pour modifier">
      {job.role || 'Poste non précisé'}
    </div>
  {/if}

  {#if job.deadline}
    <div><DeadlineBadge deadline={job.deadline} muted={job.status === 'rejected'} /></div>
  {/if}

  <div class="meta">
    <small>{appliedLabel}</small>
    <small>· dernier mouvement {ago(since)}</small>
  </div>

  {#if followUp}
    <div class="relance">
      <span class="tag warn">À relancer · {since} j sans nouvelles</span>
      <button onclick={() => jobsStore.followedUp(job.id)}>J'ai relancé</button>
    </div>
  {/if}

  <div class="actions">
    {#if job.url}
      <a href={job.url} target="_blank" rel="noreferrer">{hostOf(job.url)} ↗</a>
    {/if}
    <button class="notes-btn" onclick={() => (showNotes = !showNotes)}>
      {job.notes ? '✎ Notes' : '＋ Notes'}
    </button>
  </div>

  {#if showNotes}
    <textarea
      rows="3"
      maxlength="500"
      placeholder="Contact, salaire, étapes, impressions…"
      value={job.notes}
      onchange={(e) => jobsStore.edit(job.id, { notes: e.currentTarget.value })}></textarea>
  {:else if job.notes}
    <p class="notes">{job.notes}</p>
  {/if}
</article>

<style>
  .job {
    background: var(--field);
    border: 1px solid var(--line);
    border-radius: 12px;
    padding: 14px 16px;
    display: flex;
    flex-direction: column;
    gap: 8px;
    min-width: 0;
  }
  .job.interview,
  .job.offer {
    border-color: #4a3f80;
  }
  .job.followup {
    border-color: #5c4826;
  }
  .job.rejected {
    opacity: 0.6;
  }
  .top {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
  .status {
    width: auto;
    padding: 3px 24px 3px 8px;
    font-size: 11px;
    font-weight: 600;
    border-radius: 5px;
    background-color: var(--tag);
    color: var(--tag-text);
    border-color: transparent;
    cursor: pointer;
  }
  .applied .status {
    background-color: #1d3049;
    color: var(--blue);
  }
  .interview .status {
    background-color: var(--accent-bg);
    color: var(--accent-tag);
  }
  .offer .status {
    background-color: #1f3a2c;
    color: #8fe0b4;
  }
  .rejected .status {
    background-color: #3a1f25;
    color: #f19aa8;
  }
  h3 {
    margin: 0;
    font-size: 16px;
    cursor: text;
    word-break: break-word;
  }
  .rejected h3 {
    text-decoration: line-through;
  }
  .role {
    color: var(--soft);
    margin-top: -4px;
    cursor: text;
    word-break: break-word;
  }
  .meta {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
  }
  .relance {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    flex-wrap: wrap;
  }
  .relance button,
  .notes-btn {
    padding: 4px 9px;
    font-size: 12px;
  }
  .actions {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }
  a {
    color: var(--accent-light);
    font-size: 13px;
    text-decoration: none;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  a:hover {
    text-decoration: underline;
  }
  .notes-btn {
    margin-left: auto;
    background: none;
    color: var(--muted);
  }
  textarea {
    width: 100%;
    font-size: 13px;
    resize: vertical;
  }
  .notes {
    margin: 0;
    font-size: 13px;
    color: var(--soft);
    white-space: pre-wrap;
    word-break: break-word;
  }
  .edit {
    padding: 4px 8px;
  }
  .edit.strong {
    font-weight: 650;
  }
  .del {
    padding: 2px 7px;
    font-size: 11px;
    opacity: 0;
  }
  .tools {
    display: flex;
    gap: 4px;
  }
  .edit-btn {
    padding: 2px 7px;
    font-size: 11px;
    opacity: 0;
  }
  .job:hover .edit-btn,
  .job:hover .del,
  .del:focus-visible {
    opacity: 1;
  }
</style>
