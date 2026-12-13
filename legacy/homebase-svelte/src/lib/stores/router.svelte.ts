import type { PageId } from '../models';

export interface PageMeta {
  label: string;
  hash: string;
}

export const PAGES: Record<PageId, PageMeta> = {
  overview: { label: "Vue d'ensemble", hash: '#/' },
  meteo: { label: 'Météo', hash: '#/meteo' },
  taches: { label: 'Tâches', hash: '#/taches' },
  projets: { label: 'Projets', hash: '#/projets' },
  emploi: { label: 'Emploi', hash: '#/emploi' },
  raccourcis: { label: 'Raccourcis', hash: '#/raccourcis' },
};

const isPageId = (value: string): value is PageId => Object.hasOwn(PAGES, value);

export function pageFromHash(hash: string): PageId {
  const id = hash.replace(/^#\/?/, '');
  return isPageId(id) ? id : 'overview';
}

/** Routeur par hash (#/meteo…) : chaque entrée de navigation est une page. */
class Router {
  page = $state<PageId>(pageFromHash(location.hash));
  readonly meta = $derived(PAGES[this.page]);

  constructor() {
    window.addEventListener('hashchange', () => {
      this.page = pageFromHash(location.hash);
      window.scrollTo(0, 0);
    });
  }

  go(page: PageId): void {
    location.hash = PAGES[page].hash;
  }
}

export const router = new Router();
