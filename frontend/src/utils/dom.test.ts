import { describe, expect, it } from 'vitest';
import { isTextEntry } from './dom';

describe('isTextEntry', () => {
  it.each(['input', 'textarea', 'select'])('reconnaît un champ <%s>', (tag) => {
    expect(isTextEntry(document.createElement(tag))).toBe(true);
  });

  it('reconnaît un élément dans une zone éditable', () => {
    const zone = document.createElement('div');
    zone.setAttribute('contenteditable', 'true');
    const child = document.createElement('span');
    zone.append(child);

    expect(isTextEntry(child)).toBe(true);
  });

  it('ignore une zone explicitement non éditable', () => {
    const zone = document.createElement('div');
    zone.setAttribute('contenteditable', 'false');

    expect(isTextEntry(zone)).toBe(false);
  });

  it("ignore les autres éléments et l'absence de focus", () => {
    expect(isTextEntry(document.createElement('button'))).toBe(false);
    expect(isTextEntry(null)).toBe(false);
  });
});
