import { fileURLToPath, URL } from 'node:url'
import { env } from 'node:process'

import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

import { kakaoDev } from './kakao-dev.mjs'

const renderApi = 'https://ssafy-youth-housing-api.onrender.com'
const target = env.VITE_API_TARGET || renderApi
export default defineConfig({
  plugins: [
    target === renderApi &&
      kakaoDev(
        target,
        loadEnv('development', fileURLToPath(new URL('.', import.meta.url)))
          .VITE_KAKAO_REST_API_KEY,
      ),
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
      // 개발 기본값은 배포된 Render API. 로컬 BE는 명시적으로 선택한다.
      '/api': {
        target,
        changeOrigin: true,
      },
    },
  },
})
