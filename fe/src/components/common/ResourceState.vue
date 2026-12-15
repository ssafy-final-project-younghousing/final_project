<script setup>
import { RouterLink } from 'vue-router'

defineProps({
  loading: Boolean,
  error: { type: Error, default: null },
  back: { type: [String, Object], default: null },
})
defineEmits(['retry'])
</script>

<template>
  <p v-if="loading" class="muted" role="status">정보를 불러오고 있어요.</p>
  <div v-else-if="error" class="panel stack">
    <p class="status-error" role="alert">{{ error.message }}</p>
    <div v-if="back || error.status !== 404" class="button-row">
      <RouterLink v-if="back" class="button button-outline" :to="back">목록으로</RouterLink>
      <button
        v-if="error.status !== 404"
        class="button button-secondary"
        type="button"
        @click="$emit('retry')"
      >
        다시 불러오기
      </button>
    </div>
  </div>
</template>
