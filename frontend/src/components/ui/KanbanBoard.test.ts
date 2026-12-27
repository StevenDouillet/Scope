import { mount } from '@vue/test-utils';
import { describe, expect, it, vi } from 'vitest';
import { defineComponent, h } from 'vue';
import KanbanBoard from './KanbanBoard.vue';

type Status = 'A' | 'B';
interface Item {
  id: string;
  status: Status;
}

const columns = [
  { value: 'A' as const, label: 'Colonne A', color: 'red' },
  { value: 'B' as const, label: 'Colonne B', color: 'blue' },
];

function mountBoard(items: Item[], movePicker = false) {
  return mount(
    defineComponent(
      () => () =>
        h(
          KanbanBoard<Item, Status>,
          { columns, items, statusOf: (item: Item) => item.status, movePicker },
          { card: ({ item }: { item: Item }) => h('span', { class: 'card' }, item.id) },
        ),
    ),
  );
}

function dataTransfer(): DataTransfer {
  const store = new Map<string, string>();
  return {
    setData: (type: string, value: string) => store.set(type, value),
    getData: (type: string) => store.get(type) ?? '',
    effectAllowed: 'all',
  } as unknown as DataTransfer;
}

describe('kanban', () => {
  it('répartit les cartes par colonne avec leur nombre', () => {
    const wrapper = mountBoard([
      { id: 'x', status: 'A' },
      { id: 'y', status: 'A' },
    ]);

    const [first, second] = wrapper.findAll('section');
    expect(first?.find('h3').text()).toBe('Colonne A');
    expect(first?.find('.column__count').text()).toBe('2');
    expect(second?.find('.column__placeholder-drop').text()).toBe('Glisse une carte ici');
  });

  describe('sur mobile', () => {
    it("affiche d'abord la première colonne qui contient des cartes", () => {
      const wrapper = mountBoard([{ id: 'x', status: 'B' }]);

      const [first, second] = wrapper.findAll('section');
      expect(first?.classes()).not.toContain('column--shown');
      expect(second?.classes()).toContain('column--shown');
    });

    it('change de colonne avec les onglets', async () => {
      const wrapper = mountBoard([{ id: 'x', status: 'B' }]);

      await wrapper.findAll('[role="tab"]')[0]?.trigger('click');

      expect(wrapper.findAll('section')[0]?.classes()).toContain('column--shown');
      expect(wrapper.find('[role="tab"][aria-selected="true"]').text()).toContain('Colonne A');
    });
  });

  describe('liste « Déplacer vers »', () => {
    it("n'apparaît que si la page la demande", () => {
      expect(
        mountBoard([{ id: 'x', status: 'A' }])
          .find('.column__move')
          .exists(),
      ).toBe(false);
    });

    it('signale le déplacement vers la colonne choisie', async () => {
      const wrapper = mountBoard([{ id: 'x', status: 'A' }], true);
      const board = wrapper.findComponent(KanbanBoard);

      await wrapper.find('.column__move select').setValue('B');

      expect(board.emitted('move')).toEqual([['x', 'B', null]]);
    });
  });

  it('signale le déplacement d’une carte vers une autre colonne', async () => {
    const wrapper = mountBoard([{ id: 'x', status: 'A' }]);
    const board = wrapper.findComponent(KanbanBoard);
    const transfer = dataTransfer();

    await wrapper.find('[role="listitem"]').trigger('dragstart', { dataTransfer: transfer });
    await wrapper.findAll('section')[1]?.trigger('drop', { dataTransfer: transfer });

    expect(board.emitted('move')).toEqual([['x', 'B', null]]);
  });

  describe('ordre dans une colonne', () => {
    /** Cartes de 100 px de haut empilées ; dépose `id` à la hauteur `clientY`. */
    async function dropAt(id: string, clientY: number) {
      const wrapper = mountBoard([
        { id: 'x', status: 'A' },
        { id: 'y', status: 'A' },
        { id: 'z', status: 'A' },
      ]);
      const cards = wrapper.findAll<HTMLElement>('[data-card-id]');
      cards.forEach((card, index) => {
        vi.spyOn(card.element, 'getBoundingClientRect').mockReturnValue(
          new DOMRect(0, index * 100, 200, 100),
        );
      });
      const transfer = dataTransfer();
      await wrapper.find(`[data-card-id="${id}"]`).trigger('dragstart', { dataTransfer: transfer });
      await wrapper.find('section').trigger('dragover', { dataTransfer: transfer, clientY });
      const marked = wrapper
        .findAll('.column__card--drop-before')
        .map((card) => card.attributes('data-card-id'));
      await wrapper.find('section').trigger('drop', { dataTransfer: transfer, clientY });
      return { marked, moves: wrapper.findComponent(KanbanBoard).emitted('move') };
    }

    it('insère avant la carte survolée et montre l’emplacement', async () => {
      expect(await dropAt('z', 120)).toEqual({ marked: ['y'], moves: [['z', 'A', 'y']] });
    });

    it('place en fin de colonne sous la dernière carte', async () => {
      expect((await dropAt('x', 290)).moves).toEqual([['x', 'A', null]]);
    });
  });

  describe('création dans une colonne', () => {
    function mountWithCreate() {
      return mount(KanbanBoard<Item, Status>, {
        props: { columns, items: [], statusOf: (item: Item) => item.status, createLabel: 'Carte' },
        attachTo: document.body,
      });
    }

    it('n’est proposée que si la page la demande', () => {
      expect(mountBoard([]).find('.column__create').exists()).toBe(false);
    });

    it('crée dans la colonne choisie et reste ouverte pour la suivante', async () => {
      const wrapper = mountWithCreate();

      await wrapper.find('[aria-label="Carte dans « Colonne B »"]').trigger('click');
      const input = wrapper.find<HTMLInputElement>('section:nth-child(2) input');
      expect(document.activeElement).toBe(input.element);
      await input.setValue('Établi');
      await wrapper.find('form').trigger('submit');

      expect(wrapper.emitted('create')).toEqual([['B', 'Établi']]);
      expect(input.element.value).toBe('');
      wrapper.unmount();
    });

    it('se referme avec Échap', async () => {
      const wrapper = mountWithCreate();

      await wrapper.find('.column__create-button').trigger('click');
      await wrapper.find('form').trigger('keydown', { key: 'Escape' });

      expect(wrapper.find('form').exists()).toBe(false);
      wrapper.unmount();
    });
  });

  it('ignore un dépôt à la même place', async () => {
    const wrapper = mountBoard([{ id: 'x', status: 'A' }]);
    const board = wrapper.findComponent(KanbanBoard);
    const transfer = dataTransfer();

    await wrapper.find('[role="listitem"]').trigger('dragstart', { dataTransfer: transfer });
    await wrapper.findAll('section')[0]?.trigger('drop', { dataTransfer: transfer });

    expect(board.emitted('move')).toBeUndefined();
  });
});
