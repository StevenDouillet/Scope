import { mount as mountBase, RouterLinkStub } from '@vue/test-utils';
import { afterEach, describe, expect, it, vi } from 'vitest';
import type { Project, Subtask } from '@/services/api/projectsApi';
import ProjectCard from './ProjectCard.vue';
import { aProject } from './testing';

const mount = (
  component: typeof ProjectCard,
  options: { props: { project: Project; activeTag: null } },
) => mountBase(component, { ...options, global: { stubs: { RouterLink: RouterLinkStub } } });

const subtasks: Subtask[] = [
  { id: 's1', title: 'Revoir le design', status: 'DONE' },
  { id: 's2', title: 'Synchro avec sso google', status: 'TODO' },
];

describe('carte de projet', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('affiche le statut, la progression et les sous-tâches', () => {
    const wrapper = mount(ProjectCard, {
      props: { project: aProject({ status: 'ACTIVE', subtasks }), activeTag: null },
    });

    expect(wrapper.classes()).toContain('project--active');
    expect(wrapper.find<HTMLSelectElement>('select').element.value).toBe('ACTIVE');
    expect(wrapper.find('.project__progress small').text()).toBe('1/2');
    expect(wrapper.find('.bar i').attributes('style')).toContain('width: 50%');
    expect(wrapper.findAll('li')).toHaveLength(2);
    expect(wrapper.find('li').classes()).toContain('project__subtask--done');
  });

  it('résume le travail restant', () => {
    const wrapper = mount(ProjectCard, {
      props: { project: aProject({ subtasks }), activeTag: null },
    });

    expect(wrapper.find('.project__foot').text()).toContain('1 à faire');
  });

  it('propose d’ajouter des étapes quand il n’y a pas de sous-tâche', async () => {
    const wrapper = mount(ProjectCard, { props: { project: aProject(), activeTag: null } });

    expect(wrapper.find('form').exists()).toBe(false);
    await wrapper.find('.project__add-steps').trigger('click');

    expect(wrapper.find('input[placeholder="＋ Sous-tâche…"]').exists()).toBe(true);
  });

  it('ajoute une sous-tâche avec Entrée', async () => {
    const wrapper = mount(ProjectCard, {
      props: { project: aProject({ subtasks }), activeTag: null },
    });

    await wrapper.find('.project__new-subtask').setValue('Visu application apple');
    await wrapper.find('form').trigger('submit');

    expect(wrapper.emitted('addSubtask')).toEqual([['Visu application apple']]);
    expect(wrapper.find<HTMLInputElement>('.project__new-subtask').element.value).toBe('');
  });

  it('renomme le titre et une sous-tâche au double-clic', async () => {
    const wrapper = mount(ProjectCard, {
      props: { project: aProject({ subtasks }), activeTag: null },
    });

    await wrapper.find('h3').trigger('dblclick');
    await wrapper.find('.project__edit').setValue('Scope web');
    await wrapper.find('.project__edit').trigger('keydown', { key: 'Enter' });
    await wrapper.find('li span').trigger('dblclick');
    await wrapper.find('.project__edit').setValue('Design v2');
    await wrapper.find('.project__edit').trigger('blur');

    expect(wrapper.emitted('rename')).toEqual([['Scope web']]);
    expect(wrapper.emitted('renameSubtask')).toEqual([['s1', 'Design v2']]);
  });

  it('change le statut depuis le sélecteur', async () => {
    const wrapper = mount(ProjectCard, { props: { project: aProject(), activeTag: null } });

    await wrapper.find('select').setValue('PAUSED');

    expect(wrapper.emitted('setStatus')).toEqual([['PAUSED']]);
  });

  it('demande confirmation avant de supprimer', async () => {
    const confirm = vi
      .spyOn(window, 'confirm')
      .mockReturnValueOnce(false)
      .mockReturnValueOnce(true);
    const wrapper = mount(ProjectCard, { props: { project: aProject(), activeTag: null } });
    const button = wrapper.find('button[aria-label="Supprimer le projet"]');

    await button.trigger('click');
    await button.trigger('click');

    expect(confirm).toHaveBeenCalledWith('Supprimer « Scope » et ses sous-tâches ?');
    expect(wrapper.emitted('remove')).toHaveLength(1);
  });
});
