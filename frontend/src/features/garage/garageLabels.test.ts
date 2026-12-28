import { beforeEach, describe, expect, it } from 'vitest';
import { setLocale } from '@/i18n';
import type { DueItem } from '@/services/api/garageApi';
import { dueLabel, dueText, kmText } from './garageLabels';

const due = (changes: Partial<DueItem>): DueItem => ({
  source: 'SCHEDULE',
  id: 'd1',
  vehicleId: 'v1',
  vehicleName: 'BMW M2',
  kind: 'ENGINE_OIL',
  title: null,
  level: 'DUE_SOON',
  dueOn: null,
  remainingDays: null,
  dueKm: null,
  remainingKm: null,
  recurring: true,
  snoozedUntil: null,
  ...changes,
});

/** Les espaces insécables des nombres sont ramenées à des espaces ordinaires. */
const plain = (text: string): string => text.replace(/\s/g, ' ');

describe('textes du garage', () => {
  beforeEach(() => {
    setLocale('fr');
  });

  it('annonce ce qui reste, sur tous les critères', () => {
    const text = dueText(due({ remainingDays: 23, remainingKm: 850 }));

    expect(plain(text)).toBe('À prévoir dans 850 km ou 23 jours.');
  });

  it('en retard, ne cite que les critères dépassés', () => {
    const text = dueText(
      due({
        level: 'OVERDUE',
        remainingDays: -4,
        remainingKm: 1200,
      }),
    );

    expect(plain(text)).toBe('Échéance dépassée de 4 jours.');
  });

  it('dit « aujourd’hui » plutôt que « 0 jour »', () => {
    expect(dueText(due({ remainingDays: 0 }))).toBe('À faire aujourd’hui.');
  });

  it('préfère l’intitulé saisi au nom du type', () => {
    expect(dueLabel(due({}))).toBe('Vidange moteur');
    expect(dueLabel(due({ title: 'Plaquettes avant' }))).toBe('Plaquettes avant');
    expect(dueLabel(due({ source: 'DOCUMENT', kind: 'INSURANCE' }))).toBe('Assurance');
  });

  it('écrit les kilomètres avec leur unité', () => {
    expect(plain(kmText(45800))).toBe('45 800 km');
    expect(kmText(null)).toBe('');
  });
});
