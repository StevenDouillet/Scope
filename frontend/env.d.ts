/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** URL de base de l'API (vide en dev : le proxy Vite redirige `/api`). */
  readonly VITE_API_BASE_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
