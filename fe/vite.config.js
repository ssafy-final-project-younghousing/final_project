import { fileURLToPath, URL } from 'node:url'
import { env } from 'node:process'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    // 개발자별로 포트가 겹치면 Vite가 3000 다음 빈 포트로 자동 증가 (최대 3007까지 사용).
    // 그 이상 열려 있으면 strictPort=false라 범위를 벗어난 포트도 쓸 수 있음 — be/AGENTS.md 쪽
    // CORS 허용 포트(localhost:3000~3007)와 맞추려면 3007 이내로 유지할 것.
    port: 3000,
    strictPort: false,
    proxy: {
      // be(Spring Boot, :8080)로 보낼 API 요청. fe 코드에서는 '/api/...'로만 호출하면 됨.
      '/api': {
        target: env.VITE_API_TARGET || 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
