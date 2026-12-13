// Doit rester le premier import : capture le retour de Google avant le routeur.
import { pendingRedirectFragment } from './features/auth/pendingRedirect';
import { createPinia } from 'pinia';
import { createApp } from 'vue';
import App from './App.vue';
import { router } from './router';
import { useSessionStore } from './stores/session';
import './styles/main.scss';

const app = createApp(App).use(createPinia());
void useSessionStore().initialize(pendingRedirectFragment);
app.use(router).mount('#app');
