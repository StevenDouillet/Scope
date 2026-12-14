/**
 * Tracés des icônes de l'interface (grille 24 × 24, trait de 2 px, sans remplissage).
 *
 * Dessins inspirés du jeu libre Lucide (licence ISC), réécrits en chemins SVG
 * pour ne dépendre d'aucune bibliothèque. Les formes simples (rectangles,
 * cercles, segments) sont construites par les fonctions ci-dessous.
 */

const n = (value: number): string => String(value);

/** Rectangle à coins arrondis. */
function rect(x: number, y: number, width: number, height: number, r: number): string {
  const w = width - 2 * r;
  const h = height - 2 * r;
  const arc = (dx: number, dy: number) => `a${n(r)} ${n(r)} 0 0 1 ${n(dx)} ${n(dy)}`;
  return `M${n(x + r)} ${n(y)}h${n(w)}${arc(r, r)}v${n(h)}${arc(-r, r)}h${n(-w)}${arc(-r, -r)}v${n(-h)}${arc(r, -r)}z`;
}

function circle(cx: number, cy: number, r: number): string {
  return `M${n(cx - r)} ${n(cy)}a${n(r)} ${n(r)} 0 1 0 ${n(2 * r)} 0a${n(r)} ${n(r)} 0 1 0 ${n(-2 * r)} 0`;
}

export const ICONS = {
  overview: [
    rect(3, 3, 7, 9, 1),
    rect(14, 3, 7, 5, 1),
    rect(14, 12, 7, 9, 1),
    rect(3, 16, 7, 5, 1),
  ],
  weather: [
    'M12 2v2',
    'm4.93 4.93 1.41 1.41',
    'M20 12h2',
    'm19.07 4.93-1.41 1.41',
    'M15.947 12.65a4 4 0 0 0-5.925-4.128',
    'M13 22H7a5 5 0 1 1 4.9-6H13a3 3 0 0 1 0 6Z',
  ],
  tasks: [rect(3, 3, 18, 18, 2), 'm9 12 2 2 4-4'],
  projects: [
    'M4 20h16a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.93a2 2 0 0 1-1.66-.9l-.82-1.2A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13c0 1.1.9 2 2 2Z',
    'M8 10v4',
    'M12 10v2',
    'M16 10v6',
  ],
  jobs: ['M16 20V4a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v16', rect(2, 6, 20, 14, 2)],
  shortcuts: [
    'M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71',
    'M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71',
  ],
  settings: [
    'M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z',
    circle(12, 12, 3),
  ],
  signOut: ['M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4', 'm16 17 5-5-5-5', 'M21 12H9'],
  collapse: [rect(3, 3, 18, 18, 2), 'M9 3v18', 'm16 15-3-3 3-3'],
  expand: [rect(3, 3, 18, 18, 2), 'M9 3v18', 'm14 9 3 3-3 3'],
  mail: [rect(2, 4, 20, 16, 2), 'm22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7'],
  lock: [rect(3, 11, 18, 11, 2), 'M7 11V7a5 5 0 0 1 10 0v4'],
  mailCheck: [
    'M22 13V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h8',
    'm22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7',
    'm16 19 2 2 4-4',
  ],
  circleAlert: [circle(12, 12, 10), 'M12 8v4', 'M12 16h.01'],
  arrowLeft: ['m12 19-7-7 7-7', 'M19 12H5'],
  eye: ['M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z', circle(12, 12, 3)],
  eyeOff: [
    'M10.73 5.08A10.4 10.4 0 0 1 12 5c7 0 10 7 10 7a13.2 13.2 0 0 1-1.67 2.68',
    'M6.61 6.61A13.5 13.5 0 0 0 2 12s3 7 10 7a9.7 9.7 0 0 0 5.39-1.61',
    'M14.12 14.12a3 3 0 1 1-4.24-4.24',
    'm2 2 20 20',
  ],
  user: ['M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2', circle(12, 7, 4)],
} satisfies Record<string, readonly string[]>;

export type IconName = keyof typeof ICONS;
