import { describe, expect, it } from 'vitest';
import { daysSince, jobStats, needsFollowUp, sortJobs } from './jobStatuses';
import { aJob } from './testing';

const NOW = new Date('2026-12-14T12:00:00Z');
const daysAgo = (days: number) => new Date(NOW.getTime() - days * 86_400_000).toISOString();

describe('étapes des candidatures', () => {
  it('compte les jours entiers depuis le dernier mouvement', () => {
    expect(daysSince(daysAgo(0.5), NOW)).toBe(0);
    expect(daysSince(daysAgo(7.2), NOW)).toBe(7);
    expect(daysSince('2027-01-01T00:00:00Z', NOW)).toBe(0);
  });

  it('conseille une relance après 7 jours sans nouvelles, postulé ou en entretien', () => {
    expect(needsFollowUp(aJob({ lastActivityAt: daysAgo(7) }), NOW)).toBe(true);
    expect(needsFollowUp(aJob({ lastActivityAt: daysAgo(6) }), NOW)).toBe(false);
    expect(needsFollowUp(aJob({ status: 'INTERVIEW', lastActivityAt: daysAgo(9) }), NOW)).toBe(
      true,
    );
    expect(needsFollowUp(aJob({ status: 'OFFER', lastActivityAt: daysAgo(30) }), NOW)).toBe(false);
  });

  it('trie offres, entretiens, postulées (relances d’abord), à postuler, refusées', () => {
    const sorted = sortJobs(
      [
        aJob({ id: 'refus', status: 'REJECTED' }),
        aJob({ id: 'envie', status: 'WISHLIST' }),
        aJob({ id: 'récente', lastActivityAt: daysAgo(1) }),
        aJob({ id: 'relance', lastActivityAt: daysAgo(10) }),
        aJob({ id: 'entretien', status: 'INTERVIEW', lastActivityAt: daysAgo(1) }),
        aJob({ id: 'offre', status: 'OFFER' }),
      ],
      NOW,
    );

    expect(sorted.map((job) => job.id)).toEqual([
      'offre',
      'entretien',
      'relance',
      'récente',
      'envie',
      'refus',
    ]);
  });

  it('calcule les indicateurs du haut de page', () => {
    const stats = jobStats(
      [
        aJob({ status: 'WISHLIST' }),
        aJob({ lastActivityAt: daysAgo(8) }),
        aJob({ status: 'INTERVIEW', lastActivityAt: daysAgo(1) }),
        aJob({ status: 'OFFER' }),
        aJob({ status: 'REJECTED' }),
      ],
      NOW,
    );

    expect(stats).toEqual({
      total: 5,
      sent: 4,
      active: 2,
      interviews: 1,
      offers: 1,
      followUps: 1,
      responseRate: 75,
    });
  });
});
