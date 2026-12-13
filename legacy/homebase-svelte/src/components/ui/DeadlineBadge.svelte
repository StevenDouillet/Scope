<script lang="ts">
  import { daysUntil, deadlineLabel } from '../../lib/domain/deadlines';
  import { clock } from '../../lib/stores/clock.svelte';

  interface Props {
    deadline: string;
    /** Élément terminé : la deadline n'est plus une alerte. */
    muted?: boolean;
  }

  let { deadline, muted = false }: Props = $props();

  const days = $derived(daysUntil(deadline, clock.now));
  const label = $derived(deadlineLabel(deadline, clock.now));
  const overdue = $derived(days !== null && days < 0);
  const full = $derived(
    new Date(`${deadline}T00:00`).toLocaleDateString('fr-FR', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric',
    }),
  );
</script>

<span class="deadline" class:overdue class:muted title="Deadline : {full}">
  <svg viewBox="0 0 16 16" aria-hidden="true">
    <circle cx="8" cy="9" r="5.5" />
    <path d="M8 6v3.2l2 1.3M6 1.5h4" />
  </svg>
  {label}
</span>

<style>
  .deadline {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    font-size: 11px;
    font-weight: 600;
    padding: 3px 7px;
    border-radius: 5px;
    background: #3d1a22;
    color: #ff8a9b;
    border: 1px solid #6b2a37;
    white-space: nowrap;
    flex-shrink: 0;
  }
  .deadline.overdue {
    background: #e5485d;
    border-color: #e5485d;
    color: #fff;
  }
  .deadline.muted {
    background: var(--tag);
    border-color: transparent;
    color: var(--muted);
    text-decoration: line-through;
  }
  svg {
    width: 12px;
    height: 12px;
    fill: none;
    stroke: currentColor;
    stroke-width: 1.6;
    stroke-linecap: round;
  }
</style>
