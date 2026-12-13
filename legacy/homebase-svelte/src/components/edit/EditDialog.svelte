<script lang="ts">
  import { JOB_STATUSES } from '../../lib/domain/jobs';
  import { PROJECT_STATUSES } from '../../lib/domain/projects';
  import { TASK_STATUSES } from '../../lib/domain/tasks';
  import type { JobStatus, ProjectStatus, TaskStatus } from '../../lib/models';
  import { jobsStore } from '../../lib/stores/jobs.svelte';
  import { projectsStore } from '../../lib/stores/projects.svelte';
  import { tasksStore } from '../../lib/stores/tasks.svelte';
  import { ui } from '../../lib/stores/ui.svelte';
  import { normalizeUrl } from '../../lib/utils/url';
  import Modal from '../ui/Modal.svelte';

  const target = $derived(ui.editing);
  const task = $derived(
    target?.kind === 'task' ? tasksStore.items.find((t) => t.id === target.id) : undefined,
  );
  const project = $derived(
    target?.kind === 'project' ? projectsStore.items.find((p) => p.id === target.id) : undefined,
  );
  const job = $derived(
    target?.kind === 'job' ? jobsStore.items.find((j) => j.id === target.id) : undefined,
  );

  // Brouillon, rempli à l'ouverture.
  let text = $state('');
  let status = $state('');
  let deadline = $state('');
  let prio = $state(false);
  let company = $state('');
  let role = $state('');
  let url = $state('');
  let notes = $state('');

  let openedFor = '';
  $effect(() => {
    const key = target ? `${target.kind}:${target.id}` : '';
    if (key === openedFor) return;
    openedFor = key;
    if (task) {
      ({ text, status, prio } = task);
      deadline = task.deadline ?? '';
    } else if (project) {
      ({ text, status } = project);
      deadline = project.deadline ?? '';
    } else if (job) {
      ({ company, role, url, notes, status } = job);
      deadline = job.deadline ?? '';
    }
  });

  const close = () => (ui.editing = null);

  function save(e: SubmitEvent) {
    e.preventDefault();
    const dl = deadline || null;
    if (task) {
      if (!text.trim()) return;
      tasksStore.update(task.id, {
        text: text.trim(),
        status: status as TaskStatus,
        prio,
        deadline: dl,
      });
    } else if (project) {
      if (!text.trim()) return;
      projectsStore.update(project.id, {
        text: text.trim(),
        status: status as ProjectStatus,
        deadline: dl,
      });
    } else if (job) {
      if (!company.trim()) return;
      jobsStore.edit(job.id, {
        company: company.trim(),
        role: role.trim(),
        url: url.trim() ? normalizeUrl(url) : '',
        notes,
        deadline: dl,
      });
      if (status !== job.status) jobsStore.setStatus(job.id, status as JobStatus);
    }
    ui.notify('Modifications enregistrées');
    close();
  }

  function autofocus(node: HTMLInputElement) {
    node.focus();
    node.select();
  }

  const TITLES = {
    task: 'Modifier la tâche',
    project: 'Modifier le projet',
    job: 'Modifier la candidature',
  };
  const statuses = $derived<readonly { value: string; label: string }[]>(
    task ? TASK_STATUSES : project ? PROJECT_STATUSES : JOB_STATUSES,
  );
</script>

{#if target && (task || project || job)}
  <Modal title={TITLES[target.kind]} onclose={close}>
    <form onsubmit={save} autocomplete="off">
      {#if job}
        <label>
          <span>Entreprise</span>
          <input bind:value={company} required maxlength="60" use:autofocus />
        </label>
        <label><span>Poste</span><input bind:value={role} maxlength="80" /></label>
        <label>
          <span>Lien de l'offre</span><input bind:value={url} placeholder="https://…" />
        </label>
      {:else}
        <label>
          <span>Titre</span>
          <input bind:value={text} required maxlength="140" use:autofocus />
        </label>
      {/if}

      <div class="row">
        <label>
          <span>Statut</span>
          <select bind:value={status}>
            {#each statuses as s (s.value)}<option value={s.value}>{s.label}</option>{/each}
          </select>
        </label>
        <label>
          <span>⏰ Deadline</span>
          <div class="date">
            <input type="date" bind:value={deadline} />
            {#if deadline}
              <button
                type="button"
                class="clear"
                title="Retirer la deadline"
                onclick={() => (deadline = '')}
              >
                ✕
              </button>
            {/if}
          </div>
        </label>
      </div>

      {#if task}
        <label class="check-row">
          <input type="checkbox" bind:checked={prio} />
          <span>Prioritaire</span>
        </label>
      {/if}

      {#if job}
        <label>
          <span>Notes</span>
          <textarea
            bind:value={notes}
            rows="4"
            maxlength="500"
            placeholder="Contact, salaire, étapes, impressions…"></textarea>
        </label>
      {/if}

      <div class="actions">
        <button type="button" onclick={close}>Annuler</button>
        <button type="submit" class="primary">Enregistrer</button>
      </div>
    </form>
  </Modal>
{/if}

<style>
  form {
    display: flex;
    flex-direction: column;
    gap: 14px;
  }
  label {
    display: flex;
    flex-direction: column;
    gap: 6px;
    min-width: 0;
  }
  label > span {
    font-size: 12px;
    color: var(--soft);
  }
  .row {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
  }
  .date {
    display: flex;
    gap: 6px;
  }
  .date input {
    flex: 1;
    min-width: 0;
  }
  .clear {
    padding: 4px 10px;
    font-size: 12px;
  }
  .check-row {
    flex-direction: row;
    align-items: center;
    gap: 10px;
  }
  .check-row span {
    font-size: 14px;
    color: var(--text);
  }
  textarea {
    width: 100%;
    resize: vertical;
  }
  .actions {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 4px;
  }
</style>
