import { describe, expect, it } from 'vitest';
import { createJob, filterJobs, jobStats, needsFollowUp, sortJobs, withStatus } from './jobs';

const DAY = 86_400_000;
const NOW = 100 * DAY;

describe('jobs', () => {
  it('crée une candidature datée et normalise le lien', () => {
    const j = createJob({ company: ' Acme ', role: 'Dev front', url: 'acme.fr/jobs/1' }, NOW);
    expect(j).toMatchObject({
      company: 'Acme',
      status: 'applied',
      appliedAt: NOW,
      url: 'https://acme.fr/jobs/1',
    });
    expect(createJob({ company: 'B', role: 'x', status: 'wishlist' }, NOW).appliedAt).toBeNull();
  });

  it('conseille une relance après 7 jours sans nouvelles', () => {
    const j = createJob({ company: 'A', role: 'r' }, NOW - 8 * DAY);
    expect(needsFollowUp(j, NOW)).toBe(true);
    expect(needsFollowUp(createJob({ company: 'A', role: 'r' }, NOW - 3 * DAY), NOW)).toBe(false);
    expect(needsFollowUp(withStatus(j, 'rejected', NOW - 8 * DAY), NOW)).toBe(false);
  });

  it('date la candidature au passage à « Postulé »', () => {
    const w = createJob({ company: 'A', role: 'r', status: 'wishlist' }, NOW - DAY);
    expect(withStatus(w, 'applied', NOW)).toMatchObject({ appliedAt: NOW, updated: NOW });
  });

  it('trie, filtre et calcule les stats', () => {
    const jobs = [
      createJob({ company: 'refus', role: 'r' }, NOW),
      createJob({ company: 'vieille', role: 'r' }, NOW - 10 * DAY),
      createJob({ company: 'recente', role: 'r' }, NOW - DAY),
      createJob({ company: 'souhait', role: 'r', status: 'wishlist' }, NOW),
    ];
    jobs[0] = withStatus(jobs[0]!, 'rejected', NOW);
    jobs.push(withStatus(createJob({ company: 'entretien', role: 'r' }, NOW), 'interview', NOW));

    expect(sortJobs(jobs, NOW).map((j) => j.company)).toEqual([
      'entretien',
      'vieille',
      'recente',
      'souhait',
      'refus',
    ]);
    expect(filterJobs(jobs, 'followup', NOW).map((j) => j.company)).toEqual(['vieille']);
    expect(jobStats(jobs, NOW)).toMatchObject({
      total: 5,
      sent: 4,
      active: 3,
      interviews: 1,
      followUps: 1,
      responseRate: 50,
    });
  });
});
