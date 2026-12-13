import { defineConfig } from 'wxt';

/**
 * Clé publique fixe : garantit le même identifiant d'extension sur tous les PC
 * (bfpfnohmenamiidjnhlagnbcpfifkppm), indispensable pour que chrome.storage.sync
 * retrouve les données du profil.
 */
const EXTENSION_PUBLIC_KEY =
  'MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA0fzDgnBgHhmXpJpyVBACG69T0Z4FjvaDS5kk/eNFYfq0blzWKx3oqcaBZRsfvJNSSJC/lCZj9KMtD1HIynbW+5Jfh8WWPB/zCKHtnY1MwOIrv8VIRGCs44voMtrd9eT525Rz1m8Qr4SyRCDlP962lt7lc5M9xho7mnqLMEp31ZJzgcmGKiQWQNv406JdVblnTu+ALGTDNC/4+AYXpI0IpTTkWlD8DKjsZAH+GIRQIimrKATb8GwctU3XfRTziFQE+KDKsF99lBoYwusysG7c9bupFz6/9x/q2EkSBmX6mWBVrsQHz02rh5IYxyS0dT6Sa24uSgAeCLadPrR7Bg9u/QIDAQAB';

export default defineConfig({
  srcDir: 'src',
  modules: ['@wxt-dev/module-svelte'],
  imports: false,
  manifest: {
    name: 'Homebase — Nouvel onglet',
    short_name: 'Homebase',
    description:
      'Dashboard personnel : raccourcis, tâches, météo locale. Synchronisé avec ton profil Chrome.',
    key: EXTENSION_PUBLIC_KEY,
    permissions: ['storage', 'geolocation', 'favicon'],
  },
});
