import { mount } from '@vue/test-utils';
import { afterEach, describe, expect, it, vi } from 'vitest';
import JobCard from './JobCard.vue';
import { aJob } from './testing';

const NOW = new Date('2026-12-14T12:00:00Z');

describe('carte de candidature', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('affiche la date de candidature et le dernier mouvement', () => {
    const wrapper = mount(JobCard, {
      props: { job: aJob({ lastActivityAt: '2026-12-13T09:00:00Z' }), now: NOW },
    });

    expect(wrapper.findAll('.job__meta small').map((small) => small.text())).toEqual([
      'Postulé le 10 déc.',
      '· dernier mouvement hier',
    ]);
  });

  it('propose une relance après 7 jours sans nouvelles', async () => {
    const wrapper = mount(JobCard, {
      props: { job: aJob({ lastActivityAt: '2026-12-04T09:00:00Z' }), now: NOW },
    });

    expect(wrapper.classes()).toContain('job--follow-up');
    expect(wrapper.find('.tag.warn').text()).toBe('À relancer · 10 j sans nouvelles');
    await wrapper.find('.job__follow-up button').trigger('click');
    expect(wrapper.emitted('followUp')).toHaveLength(1);
  });

  it('affiche le lien par son nom d’hôte et « Poste non précisé » sans poste', () => {
    const wrapper = mount(JobCard, {
      props: { job: aJob({ role: '', url: 'https://www.acme.fr/jobs/42' }), now: NOW },
    });

    expect(wrapper.find('a').text()).toBe('acme.fr ↗');
    expect(wrapper.find('.job__role').text()).toBe('Poste non précisé');
  });

  it('renomme l’entreprise au double-clic mais ignore un nom vide', async () => {
    const wrapper = mount(JobCard, { props: { job: aJob(), now: NOW } });

    await wrapper.find('h3').trigger('dblclick');
    await wrapper.find('.job__edit').setValue('  ');
    await wrapper.find('.job__edit').trigger('keydown', { key: 'Enter' });
    await wrapper.find('h3').trigger('dblclick');
    await wrapper.find('.job__edit').setValue('Globex');
    await wrapper.find('.job__edit').trigger('blur');

    expect(wrapper.emitted('edit')).toEqual([[{ company: 'Globex' }]]);
  });

  it('enregistre les notes à la sortie du champ', async () => {
    const wrapper = mount(JobCard, { props: { job: aJob(), now: NOW } });

    await wrapper.find('.job__notes-button').trigger('click');
    await wrapper.find('textarea').setValue('Contact : Léa');

    expect(wrapper.emitted('edit')).toEqual([[{ notes: 'Contact : Léa' }]]);
  });

  it('demande confirmation avant de supprimer', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true);
    const wrapper = mount(JobCard, { props: { job: aJob(), now: NOW } });

    await wrapper.find('button[aria-label="Supprimer la candidature"]').trigger('click');

    expect(confirm).toHaveBeenCalledWith('Supprimer la candidature « Acme » ?');
    expect(wrapper.emitted('remove')).toHaveLength(1);
  });
});
