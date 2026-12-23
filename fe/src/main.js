import './assets/main.css'
import './assets/skeleton.css'

import { createApp } from 'vue'
import { createPinia } from 'pinia'

import { installRouteRecovery } from './router/recovery.js'
import App from './App.vue'
import router, { installAuthNavigation } from './router/index.js'
import { configureHttpAuth } from './api/http.js'
import { useAuthStore } from './stores/auth.js'

const app = createApp(App)

const pinia = createPinia()
app.use(pinia)

const auth = useAuthStore(pinia)
configureHttpAuth(auth, () => {
  const redirect = router.currentRoute.value.fullPath
  void router.replace({ name: 'login', query: { redirect } })
})
installAuthNavigation(router, auth)
installRouteRecovery(router)
app.use(router)

app.mount('#app')
