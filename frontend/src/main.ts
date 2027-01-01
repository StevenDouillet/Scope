// Doit rester le premier import : capture le retour de Google avant le routeur.
import { pendingRedirectFragment } from './features/auth/pendingRedirect';
import { createPinia } from 'pinia';
import { createApp } from 'vue';
import App from './App.vue';
import { router } from './router';
import { useSessionStore } from './stores/session';
import './styles/main.scss';
import './theme';

const app = createApp(App).use(createPinia());
void useSessionStore().initialize(pendingRedirectFragment);
app.use(router);

// Le montage attend la première navigation, qui attend elle-même la session :
// sans cela, la coque (menu latéral) s'afficherait un instant avant la redirection
// vers la page de connexion.
void router.isReady().then(() => app.mount('#app'));
