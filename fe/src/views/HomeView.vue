<script setup>
import { RouterLink } from 'vue-router'
import brandSymbol from '../assets/brand-symbol.png'
import { useAuthStore } from '../stores/auth.js'

const auth = useAuthStore()
</script>

<template>
  <section class="auth-panel" aria-labelledby="home-title">
    <img :src="brandSymbol" class="auth-symbol" alt="" width="64" height="64" />
    <div>
      <h1 id="home-title">주거안심 AI 비서</h1>
      <p class="auth-description">내 계약과 보증금 반환을 관리하세요.</p>
    </div>
    <RouterLink class="button button-primary" :to="{ name: auth.user ? 'profile' : 'login' }">
      {{ auth.user ? '내 프로필' : '카카오 로그인' }}
    </RouterLink>
  </section>
</template>
