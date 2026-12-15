import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';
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

      expect(board.emitted('move')).toEqual([['x', 'B']]);
    });
  });

  it('signale le déplacement d’une carte vers une autre colonne', async () => {
    const wrapper = mountBoard([{ id: 'x', status: 'A' }]);
    const board = wrapper.findComponent(KanbanBoard);
    const transfer = dataTransfer();

    await wrapper.find('[role="listitem"]').trigger('dragstart', { dataTransfer: transfer });
    await wrapper.findAll('section')[1]?.trigger('drop', { dataTransfer: transfer });

    expect(board.emitted('move')).toEqual([['x', 'B']]);
  });

  it('ignore un dépôt dans la même colonne', async () => {
    const wrapper = mountBoard([{ id: 'x', status: 'A' }]);
    const board = wrapper.findComponent(KanbanBoard);
    const transfer = dataTransfer();

    await wrapper.find('[role="listitem"]').trigger('dragstart', { dataTransfer: transfer });
    await wrapper.findAll('section')[0]?.trigger('drop', { dataTransfer: transfer });

    expect(board.emitted('move')).toBeUndefined();
  });
});
