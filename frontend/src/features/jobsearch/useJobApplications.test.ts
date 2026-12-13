import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { jobApplicationsApi } from '@/services/api/jobApplicationsApi';
import { useToastStore } from '@/stores/toast';
import { aJob } from './testing';
import { useJobApplications } from './useJobApplications';

describe('candidatures de la page', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  it('change d’étape tout de suite, date la candidature puis envoie l’état complet', async () => {
    vi.spyOn(jobApplicationsApi, 'list').mockImplementation(() =>
      Promise.resolve([aJob({ id: 'a', status: 'WISHLIST' })]),
    );
    const update = vi.spyOn(jobApplicationsApi, 'update').mockImplementation(() => {
      const job = page.jobs.value[0];
      expect(job?.status).toBe('APPLIED');
      expect(job?.appliedAt).not.toBeNull();
      return Promise.resolve(aJob());
    });
    const page = useJobApplications();
    await page.load();

    await page.setStatus('a', 'APPLIED');

    expect(update).toHaveBeenCalledWith('a', {
      company: 'Acme',
      role: 'Développeur',
      url: '',
      notes: '',
      status: 'APPLIED',
      deadline: null,
    });
  });

  it('enregistre les notes sans toucher au dernier mouvement', async () => {
    vi.spyOn(jobApplicationsApi, 'list').mockImplementation(() =>
      Promise.resolve([aJob({ id: 'a' })]),
    );
    const update = vi.spyOn(jobApplicationsApi, 'update').mockImplementation(() => {
      expect(page.jobs.value[0]?.lastActivityAt).toBe('2026-12-10T10:00:00Z');
      return Promise.resolve(aJob());
    });
    const page = useJobApplications();
    await page.load();

    await page.change('a', { notes: 'Contact : Léa' });

    expect(update).toHaveBeenCalledWith('a', expect.objectContaining({ notes: 'Contact : Léa' }));
  });

  it('ajoute une candidature et confirme par un message', async () => {
    vi.spyOn(jobApplicationsApi, 'list').mockResolvedValue([]);
    const create = vi.spyOn(jobApplicationsApi, 'create').mockResolvedValue(aJob());
    const page = useJobApplications();
    await page.load();

    await page.add({ company: ' Acme ', role: ' Dev ', url: '', status: 'APPLIED' });

    expect(create).toHaveBeenCalledWith({
      company: 'Acme',
      role: 'Dev',
      url: '',
      status: 'APPLIED',
    });
    expect(useToastStore().message).toBe('Candidature « Acme » ajoutée');
  });

  it('note une relance', async () => {
    vi.spyOn(jobApplicationsApi, 'list').mockImplementation(() =>
      Promise.resolve([aJob({ id: 'a' })]),
    );
    const followUp = vi.spyOn(jobApplicationsApi, 'recordFollowUp').mockResolvedValue(aJob());
    const page = useJobApplications();
    await page.load();

    await page.recordFollowUp('a');

    expect(followUp).toHaveBeenCalledWith('a');
  });
});
