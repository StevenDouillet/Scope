<script lang="ts">
  import { JOB_STATUSES } from '../../lib/domain/jobs';
  import type { JobStatus } from '../../lib/models';
  import { jobsStore } from '../../lib/stores/jobs.svelte';
  import { ui } from '../../lib/stores/ui.svelte';

  let company = $state('');
  let role = $state('');
  let url = $state('');
  let status = $state<JobStatus>('applied');

  function submit(e: SubmitEvent) {
    e.preventDefault();
    if (!company.trim()) return;
    jobsStore.add({ company, role, url, status });
    ui.notify(`Candidature « ${company.trim()} » ajoutée`);
    company = role = url = '';
    jobsStore.formOpen = false;
  }

  function autofocus(node: HTMLInputElement) {
    node.focus();
  }
</script>

<form class="toolbar" onsubmit={submit} autocomplete="off">
  <input bind:value={company} placeholder="Entreprise" required maxlength="60" use:autofocus />
  <input bind:value={role} placeholder="Poste" maxlength="80" />
  <input bind:value={url} placeholder="Lien de l'offre (facultatif)" />
  <select bind:value={status} aria-label="Étape">
    {#each JOB_STATUSES as s (s.value)}<option value={s.value}>{s.label}</option>{/each}
  </select>
  <button type="submit" class="primary">Ajouter</button>
  <button type="button" onclick={() => (jobsStore.formOpen = false)}>Annuler</button>
</form>

<style>
  .toolbar {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
    margin-bottom: 18px;
  }
  input {
    flex: 1 1 170px;
  }
  select {
    width: auto;
  }
</style>
