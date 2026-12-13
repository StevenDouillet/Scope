import { describe, expect, it } from 'vitest';
import type { JobApplication, Project, Task } from '../models';
import { daysUntil, deadlineLabel, upcomingDeadlines } from './deadlines';

const NOW = new Date(2026, 11, 14, 18, 30); // 14 déc. 2026, en soirée

describe('deadlines', () => {
  it('compte en jours calendaires locaux', () => {
    expect(daysUntil('2026-12-14', NOW)).toBe(0);
    expect(daysUntil('2026-12-15', NOW)).toBe(1);
    expect(daysUntil('2026-12-10', NOW)).toBe(-4);
    expect(daysUntil(null, NOW)).toBeNull();
    expect(daysUntil('n/a', NOW)).toBeNull();
  });

  it('formate de façon lisible', () => {
    expect(deadlineLabel('2026-12-14', NOW)).toBe("Aujourd'hui");
    expect(deadlineLabel('2026-12-15', NOW)).toBe('Demain');
    expect(deadlineLabel('2026-12-10', NOW)).toBe('En retard de 4 j');
    expect(deadlineLabel('2026-12-18', NOW)).toMatch(/J-4$/);
  });

  it('liste les échéances ouvertes à moins d’un mois, retards en tête', () => {
    const task = (id: string, deadline: string | null, status: Task['status'] = 'todo'): Task => ({
      id,
      text: id,
      status,
      prio: false,
      created: 0,
      deadline,
    });
    const tasks = [
      task('loin', '2027-02-01'),
      task('bientot', '2026-12-20'),
      task('retard', '2026-12-01'),
      task('finie', '2026-12-15', 'done'),
      task('sans', null),
    ];
    const projects = [
      { id: 'p', text: 'proj', status: 'active', subtasks: [], created: 0, deadline: '2026-12-31' },
    ] as Project[];
    const jobs = [
      { id: 'j', company: 'Acme', role: 'Dev', status: 'applied', deadline: '2026-12-16' },
      { id: 'r', company: 'Refus', role: '', status: 'rejected', deadline: '2026-12-16' },
    ] as JobApplication[];

    expect(upcomingDeadlines({ tasks, projects, jobs }, NOW).map((e) => [e.kind, e.title])).toEqual(
      [
        ['task', 'retard'],
        ['job', 'Acme · Dev'],
        ['task', 'bientot'],
        ['project', 'proj'],
      ],
    );
  });
});
